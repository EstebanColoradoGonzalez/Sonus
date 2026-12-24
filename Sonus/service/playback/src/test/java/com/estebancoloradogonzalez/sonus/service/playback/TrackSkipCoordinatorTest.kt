package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Queue positions are zero-based: P1/M1 is 0. Runs the real persistence over in-memory ports. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackSkipCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val mixedQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC, PODCAST))

    @Nested
    inner class SingleSkip {
        @Test
        fun `starts the next track and registers it when next is requested`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 60_000)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to 0L)
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(1))
            }

        @Test
        fun `starts well within one second when next is requested`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(currentTime).isAtMost(SkipBurst.BURST_WINDOW_MS + PlayerUnderTest.CHECK_MS)
            }

        @Test
        fun `ends up playing when it was paused`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 60_000)
                player.engine.isPlaying = false

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.engine.isPlaying).isTrue()
            }

        @Test
        fun `does nothing when there is no queue`() =
            runTest {
                // Arrange
                val player = playerUnderTest(FakeActivePlaybackDao(emptyList()), index = 0)

                // Act
                player.skips.skip(NEXT)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).isEmpty()
                assertThat(player.repository.writeCount).isEqualTo(0)
            }

        @Test
        fun `holds the destination paused when a pause arrives during the burst`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.skips.skip(NEXT)
                player.skips.onPlayRequestChanged(isRequested = false)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(1)
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            }

        @Test
        fun `sounds the destination when another skip follows a pause during the burst`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.skips.skip(NEXT)
                player.pause()

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
            }
    }

    @Nested
    inner class NothingToPlay {
        @Test
        fun `ends the queue without trying the last track again when none can be played`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.loadAnotherQueue(damaged = setOf(0, 1, 2, 3, 4))
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.closure.isQueueEnded).isTrue()
                assertThat(player.engine.isIdle).isTrue()
                assertThat(player.engine.cued).containsExactly(0, 1, 2, 3, 4).inOrder()
            }

        @Test
        fun `plays another queue when none of the previous one could be played`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.loadAnotherQueue(damaged = setOf(0, 1, 2, 3, 4))
                advanceUntilIdle()

                // Act
                player.loadAnotherQueue(damaged = emptySet())
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.closure.isOpen).isTrue()
                assertThat(player.skips.isPlaybackExpected).isTrue()
            }
    }

    @Nested
    inner class ExpectedPlayback {
        @Test
        fun `is expected when a track sounds or is being prepared`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1)

                // Act
                val whileSounding = player.skips.isPlaybackExpected
                player.skips.skip(NEXT)
                runCurrent()
                val whilePreparing = player.skips.isPlaybackExpected

                // Assert
                assertThat(whileSounding).isTrue()
                assertThat(whilePreparing).isTrue()
            }

        @Test
        fun `is not expected when the session is paused`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1)

                // Act
                player.engine.isPlaying = false

                // Assert
                assertThat(player.skips.isPlaybackExpected).isFalse()
            }

        @Test
        fun `is not expected when the session is stopped until it is resumed`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1)

                // Act
                player.stops.stop()
                runCurrent()
                val onceStopped = player.skips.isPlaybackExpected
                player.stops.resume()
                val onceResumed = player.skips.isPlaybackExpected

                // Assert
                assertThat(onceStopped).isFalse()
                assertThat(onceResumed).isTrue()
            }

        @Test
        fun `is not expected when the queue has ended`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.isPlaybackExpected).isFalse()
            }
    }

    @Nested
    inner class Bursts {
        @Test
        fun `only the final track sounds when taps are consecutive`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                repeat(3) {
                    player.skips.skip(NEXT)
                    advanceTimeBy(TAP_INTERVAL_MS)
                }
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 0L)
            }

        @Test
        fun `stays silent and shows the original track when the burst has not settled`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.skips.skip(NEXT)
                advanceTimeBy(TAP_INTERVAL_MS)

                // Assert
                assertThat(player.engine.isSilent).isTrue()
                assertThat(player.skips.isNavigating).isTrue()
                assertThat(player.skips.displayedPoint.index).isEqualTo(0)
            }

        @Test
        fun `does not spend a tap when a damaged track is unknown to the catalog`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, damaged = setOf(1))

                // Act
                player.skips.skip(NEXT)
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 0L)
            }

        @Test
        fun `keeps the listening point when a podcast is passed over`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 0, markers = mapOf(trackId(1) to 25_000L))

                // Act
                player.skips.skip(NEXT)
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.repository.markers).containsExactly(trackId(1), 25_000L)
            }
    }

    @Nested
    inner class UnplayableTracks {
        @Test
        fun `never moves forward when going back over damaged tracks`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 2_000, damaged = setOf(0, 1))

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.engine.cued).containsExactly(1, 0).inOrder()
            }

        @Test
        fun `does not prepare a track when the catalog already knows it is unsupported`() =
            runTest {
                // Arrange
                val catalog = FakeActivePlaybackDao(List(5) { MUSIC }, unsupported = setOf(2))
                val player = playerUnderTest(catalog, index = 1)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.cued).containsExactly(3)
            }

        @Test
        fun `continues with the next track when one fails while sounding`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 2_000)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Act
                player.skips.onTrackFailed(1, isDamaged = true)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(2)
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(2))
            }
    }

    @Nested
    inner class QueueEnd {
        @Test
        fun `stops at the start of the last track when next is requested on it`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4, positionMs = 60_000)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                player.assertStoppedAt(4)
            }

        @Test
        fun `stops at the start of the last track when it finishes on its own`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4, positionMs = 210_000)

                // Act
                player.skips.onTrackCompleted(4)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `points at the last playable track when the final one is damaged`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3, damaged = setOf(4))

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(3)
            }

        @Test
        fun `points at the last playable track when the final one fails on natural advance`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3)

                // Act
                player.skips.onTrackFailed(4, isDamaged = true)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(3)
            }

        @Test
        fun `ignores next when the queue has ended`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                player.skips.onTrackCompleted(4)
                runCurrent()
                val writes = player.repository.writeCount

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).isEmpty()
                assertThat(player.repository.writeCount).isEqualTo(writes)
            }

        @Test
        fun `stays ended when play is requested`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                player.skips.onTrackCompleted(4)
                runCurrent()

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `replays the last podcast from the start when previous is requested after the end`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 3, positionMs = 1_200_000)
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 0L)
                assertThat(player.repository.markers).containsExactly(trackId(3), 1_200_000L)
                assertThat(player.skips.closure.isQueueEnded).isFalse()
            }
    }

    @Nested
    inner class PodcastListeningPoint {
        @Test
        fun `saves the exact position when the podcast is left`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, positionMs = 1_510_000)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 1_510_000L)
            }

        @Test
        fun `saves nothing when the track left is music`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2, positionMs = 90_000)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `resumes from the listening point when the podcast is reached`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2, markers = mapOf(trackId(3) to 750_000L))

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 750_000L)
                assertThat(player.repository.positionMs).isEqualTo(750_000L)
            }

        @Test
        fun `keeps the point before the restart when leaving within the threshold`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 3_000

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), PODCAST_POSITION_MS)
                assertThat(player.engine.currentIndex).isEqualTo(0)
            }

        @Test
        fun `keeps the point before the restart when both taps belong to one burst`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, positionMs = PODCAST_POSITION_MS)

                // Act
                player.skips.skip(PREVIOUS)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), PODCAST_POSITION_MS)
                assertThat(player.engine.started).containsExactly(0 to 0L)
            }

        @Test
        fun `saves the new position when leaving past the threshold after a restart`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 10_000

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 10_000L)
            }

        @Test
        fun `saves the new position when it was paused after the restart`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 2_000
                player.skips.onPlayRequestChanged(isRequested = false)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 2_000L)
            }

        private fun TestScope.restartedPodcast(): PlayerUnderTest {
            val player = playerUnderTest(mixedQueue, index = 1, positionMs = PODCAST_POSITION_MS)
            player.skips.skip(PREVIOUS)
            advanceUntilIdle()
            return player
        }
    }

    @Nested
    inner class AutomaticChanges {
        @Test
        fun `registers the new track when the previous one finishes`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.skips.onTrackReady(1)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(1))
                assertThat(player.repository.positionMs).isEqualTo(0L)
            }

        @Test
        fun `registers the first playable track when the next one is damaged`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, damaged = setOf(1))

                // Act
                player.skips.onTrackFailed(1, isDamaged = true)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(2))
            }

        @Test
        fun `drops the burst in progress when a new queue is loaded`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.skips.skip(NEXT)

                // Act
                player.skips.onSessionLoaded(startIndex = 0, savedRepeatMode = RepeatMode.OFF)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).isEmpty()
                assertThat(player.engine.isSilent).isFalse()
            }
    }

    private companion object {
        const val TAP_INTERVAL_MS = 200L
        const val PODCAST_POSITION_MS = 2_400_000L
    }
}
