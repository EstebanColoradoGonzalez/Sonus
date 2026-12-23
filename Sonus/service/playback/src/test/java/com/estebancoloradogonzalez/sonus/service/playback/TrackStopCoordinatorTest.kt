package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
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
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Queue positions are zero-based: P1/M1 is 0. Every track lasts one hour. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackStopCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val mixedQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC, PODCAST))

    @Nested
    inner class Stopping {
        @Test
        fun `keeps the track and the position when it is playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 120_000)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 2, positionMs = 120_000)
            }

        @Test
        fun `keeps the track and the position when it is paused`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 120_000)
                player.engine.isPlaying = false

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 2, positionMs = 120_000)
            }

        @Test
        fun `releases the engine and withdraws the controls when it stops`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.isIdle).isTrue()
                assertThat(player.skips.closure.areControlsWithdrawn).isTrue()
            }

        @Test
        fun `writes the session right away when it stops`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 74_000)

                // Act
                player.stops.stop()

                // Assert
                assertThat(currentTime).isEqualTo(0L)
                player.assertSessionStoppedAt(index = 0, positionMs = 74_000)
            }

        @Test
        fun `does nothing when there is no session`() =
            runTest {
                // Arrange
                val player = playerUnderTest(FakeActivePlaybackDao(emptyList()), index = 0)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.writeCount).isEqualTo(0)
                assertThat(player.skips.closure.isOpen).isTrue()
            }

        @Test
        fun `changes nothing when it is already stopped`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 74_000)
                val writes = player.repository.writeCount

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.writeCount).isEqualTo(writes)
                player.assertSessionStoppedAt(index = 0, positionMs = 74_000)
            }

        @Test
        fun `changes nothing when the queue has ended`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                player.skips.onTrackCompleted(4)
                advanceUntilIdle()
                val writes = player.repository.writeCount

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.writeCount).isEqualTo(writes)
                player.assertStoppedAt(4)
            }

        @Test
        fun `ignores a seek when it is stopped`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 74_000)

                // Act
                player.seeks.seek(120_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.sought).isEmpty()
                player.assertSessionStoppedAt(index = 0, positionMs = 74_000)
            }
    }

    @Nested
    inner class ListeningPoint {
        @Test
        fun `saves it when a podcast is playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, positionMs = 1_510_000)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 1_510_000L)
            }

        @Test
        fun `replaces it when the podcast is paused`() =
            runTest {
                // Arrange
                val markers = mapOf(trackId(3) to 750_000L)
                val player = playerUnderTest(mixedQueue, index = 3, positionMs = 840_000, markers = markers)
                player.engine.isPlaying = false

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(3), 840_000L)
            }

        @Test
        fun `saves none when the track is music`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2, positionMs = 90_000)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `keeps the earlier one when a restarted podcast is stopped within the threshold`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 2_000

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), RESTARTED_FROM_MS)
                player.assertSessionStoppedAt(index = 1, positionMs = 2_000)
            }

        @Test
        fun `saves the new one when a restarted podcast is stopped past the threshold`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 10_000

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 10_000L)
            }

        @Test
        fun `saves the new one when the restarted podcast was paused before stopping`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 2_000
                player.skips.onPlayRequestChanged(isRequested = false)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 2_000L)
            }

        @Test
        fun `saves the new one when the restarted podcast was sought before stopping`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.seeks.seek(600_000)
                player.engine.currentPositionMs = 602_000

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 602_000L)
            }

        @Test
        fun `keeps the earlier one when next follows a protected stop`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 1_000
                player.stops.stop()
                advanceUntilIdle()

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), RESTARTED_FROM_MS)
            }

        @Test
        fun `keeps the earlier one when it is resumed and left within the threshold`() =
            runTest {
                // Arrange
                val player = resumedAfterProtectedStop()
                player.engine.currentPositionMs = 2_000

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), RESTARTED_FROM_MS)
            }

        @Test
        fun `saves the new one when it is resumed and left past the threshold`() =
            runTest {
                // Arrange
                val player = resumedAfterProtectedStop()
                player.engine.currentPositionMs = 20_000

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 20_000L)
            }

        @Test
        fun `keeps the protection when a pause arrives with the session stopped`() =
            runTest {
                // Arrange
                val player = restartedPodcast()
                player.engine.currentPositionMs = 1_000
                player.stops.stop()
                advanceUntilIdle()

                // Act
                player.skips.onPlayRequestChanged(isRequested = false)

                // Assert
                assertThat(player.skips.protection.covers(TrackCut(index = 1, positionMs = 1_000))).isTrue()
            }

        private fun TestScope.restartedPodcast(): PlayerUnderTest {
            val player = playerUnderTest(mixedQueue, index = 1, positionMs = RESTARTED_FROM_MS)
            player.skips.skip(PREVIOUS)
            advanceUntilIdle()
            player.sound()
            return player
        }

        private fun TestScope.resumedAfterProtectedStop(): PlayerUnderTest {
            val player = restartedPodcast()
            player.engine.currentPositionMs = 1_000
            player.stops.stop()
            player.stops.resume()
            advanceUntilIdle()
            player.sound()
            return player
        }
    }

    @Nested
    inner class WhilePreparing {
        @Test
        fun `stops at the destination when its track has not sounded yet`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2, markers = mapOf(trackId(3) to 750_000L))
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 3, positionMs = 750_000)
                assertThat(player.repository.markers).containsExactly(trackId(3), 750_000L)
            }

        @Test
        fun `creates no listening point when the podcast has not sounded yet`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 0)
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = 0)
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `stays at the track being prepared when it stops during an automatic advance`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2, markers = mapOf(trackId(3) to 750_000L))
                player.engine.cue(3)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 3, positionMs = 0)
                assertThat(player.repository.markers).containsExactly(trackId(3), 750_000L)
            }

        @Test
        fun `does not continue to the next track when it stops while passing over a damaged one`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, damaged = setOf(1))
                player.engine.cue(1)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = 0)
                assertThat(player.engine.cued).containsExactly(1)
            }
    }

    @Nested
    inner class DuringSkips {
        @Test
        fun `discards the skips when they have not settled`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 74_000)
                repeat(3) { player.skips.skip(NEXT) }
                advanceTimeBy(TAP_INTERVAL_MS)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 0, positionMs = 74_000)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `discards the skips when it was paused`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3, positionMs = 2_000)
                player.engine.isPlaying = false
                repeat(2) { player.skips.skip(PREVIOUS) }

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 3, positionMs = 2_000)
            }

        @Test
        fun `saves the listening point when the original track is a podcast`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, positionMs = 1_510_000)
                player.skips.skip(NEXT)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = 1_510_000)
                assertThat(player.repository.markers).containsExactly(trackId(1), 1_510_000L)
            }

        @Test
        fun `goes back to the ended queue when it had ended before the skips`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                player.skips.onTrackCompleted(4)
                player.skips.skip(PREVIOUS)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `stays stopped at the same point when the skips came after stopping`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 1, positionMs = 60_000)
                player.skips.skip(NEXT)
                advanceTimeBy(TAP_INTERVAL_MS)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = 60_000)
                assertThat(player.engine.isIdle).isTrue()
            }
    }

    @Nested
    inner class Resuming {
        @Test
        fun `continues from the saved position when the track is music`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 74_000)

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(0 to 74_000L)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.skips.closure.isOpen).isTrue()
            }

        @Test
        fun `continues from the saved position when the track is a podcast`() =
            runTest {
                // Arrange
                val player = stoppedAt(mixedQueue, index = 1, positionMs = 1_510_000)

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to 1_510_000L)
            }

        @Test
        fun `starts without waiting for more taps when it resumes`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 74_000)
                val stoppedTime = currentTime

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(currentTime - stoppedTime).isEqualTo(PlayerUnderTest.CHECK_MS)
            }

        @Test
        fun `keeps the controls withdrawn when the track is still being checked`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 74_000)

                // Act
                player.stops.resume()

                // Assert
                assertThat(player.skips.isNavigating).isTrue()
                assertThat(player.skips.closure.areControlsWithdrawn).isTrue()
            }

        @Test
        fun `brings the controls back when the track plays`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 74_000)

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.closure.areControlsWithdrawn).isFalse()
            }

        @Test
        fun `starts the next track from the beginning when the file is gone`() =
            runTest {
                // Arrange
                val damaged = mutableSetOf<Int>()
                val player = stoppedAt(albumQueue, index = 2, positionMs = 120_000, damaged)
                damaged += 2

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 0L)
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(3))
                assertThat(player.repository.positionMs).isEqualTo(0L)
            }

        @Test
        fun `starts the next track from the beginning when it was purged from the catalog`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 2, positionMs = 120_000)
                albumQueue.purged = setOf(2)

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 0L)
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(3))
            }

        @Test
        fun `ends the queue in silence when the last file is gone`() =
            runTest {
                // Arrange
                val damaged = mutableSetOf<Int>()
                val player = stoppedAt(albumQueue, index = 4, positionMs = 120_000, damaged)
                damaged += 4

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(3)
                assertThat(player.engine.started).isEmpty()
                assertThat(player.skips.closure.areControlsWithdrawn).isTrue()
            }

        @Test
        fun `can be stopped again when it has not sounded yet`() =
            runTest {
                // Arrange
                val player = stoppedAt(mixedQueue, index = 1, positionMs = 1_510_000)
                player.stops.resume()

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = 1_510_000)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `plays the new content when another queue replaces the stopped one`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 2, positionMs = 120_000)

                // Act
                player.loadAnotherQueue(damaged = emptySet())
                val withdrawnWhilePreparing = player.skips.closure.areControlsWithdrawn
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.closure.isOpen).isTrue()
                assertThat(withdrawnWhilePreparing).isTrue()
                assertThat(player.skips.closure.areControlsWithdrawn).isFalse()
            }
    }

    @Nested
    inner class AtTheEnd {
        @Test
        fun `stops at the end when the track was paused there`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(albumQueue, index = 1)

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = END_MS)
            }

        @Test
        fun `starts the next track when it resumes`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(albumQueue, index = 1)
                player.stops.stop()

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
            }

        @Test
        fun `ends the queue when it resumes on the last track`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(albumQueue, index = 4)
                player.stops.stop()

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `forgets the listening point when a podcast stopped there is resumed`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(mixedQueue, index = 1, markers = mapOf(trackId(1) to 3_300_000L))
                player.stops.stop()

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.repository.markers).isEmpty()
            }

        private fun TestScope.pausedAtEnd(
            queue: FakeActivePlaybackDao,
            index: Int,
            markers: Map<Long, Long> = emptyMap(),
        ): PlayerUnderTest {
            val player = playerUnderTest(queue, index, markers = markers)
            player.engine.isPlaying = false
            player.seeks.seek(END_MS)
            return player
        }
    }

    @Nested
    inner class SkippingFromStopped {
        @Test
        fun `plays the next track when next is requested`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 1, positionMs = 60_000)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.skips.closure.areControlsWithdrawn).isFalse()
            }

        @Test
        fun `passes over a damaged track when next is requested`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 1, positionMs = 60_000, damaged = setOf(2))

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 0L)
            }

        @Test
        fun `resumes the next podcast from its listening point`() =
            runTest {
                // Arrange
                val player = stoppedAt(mixedQueue, 2, positionMs = 60_000, markers = mapOf(trackId(3) to 750_000L))

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 750_000L)
            }

        @Test
        fun `ends the queue in silence when there is no next track`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 4, positionMs = 60_000)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.started).isEmpty()
                assertThat(player.skips.closure.areControlsWithdrawn).isTrue()
            }

        @Test
        fun `ends the queue at the same track when the only one left is damaged`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 3, positionMs = 60_000, damaged = setOf(4))

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(3)
            }

        @Test
        fun `restarts the track when previous is requested past the threshold`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 2, positionMs = 10_000)

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
            }

        @Test
        fun `plays the previous track when previous is requested within the threshold`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 2, positionMs = 2_000)

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to 0L)
            }

        @Test
        fun `restarts the first track when there is no previous one`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 0, positionMs = 2_000)

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(0 to 0L)
            }

        @Test
        fun `counts the skip when it arrives right after resuming`() =
            runTest {
                // Arrange
                val player = stoppedAt(albumQueue, index = 1, positionMs = 60_000)

                // Act
                player.stops.resume()
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
            }
    }

    private fun TestScope.stoppedAt(
        queue: FakeActivePlaybackDao,
        index: Int,
        positionMs: Long,
        damaged: Set<Int> = emptySet(),
        markers: Map<Long, Long> = emptyMap(),
    ): PlayerUnderTest {
        val player = playerUnderTest(queue, index, positionMs, damaged, markers)
        player.stops.stop()
        advanceUntilIdle()
        return player
    }

    private companion object {
        const val END_MS = 3_600_000L
        const val RESTARTED_FROM_MS = 2_400_000L
        const val TAP_INTERVAL_MS = 200L
    }
}
