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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Queue positions are zero-based and every track lasts one hour. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackSeekCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val mixedQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC, PODCAST))

    @Nested
    inner class WithinTheTrack {
        @Test
        fun `keeps playing from the target when it is playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 74_000)

                // Act
                player.seeks.seek(148_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.sought).containsExactly(148_000L)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.repository.positionMs).isEqualTo(148_000L)
            }

        @Test
        fun `stays paused at the target when it is paused`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 60_000)
                player.engine.isPlaying = false

                // Act
                player.seeks.seek(190_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.sought).containsExactly(190_000L)
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.repository.positionMs).isEqualTo(190_000L)
            }

        @Test
        fun `saves the current track when the seek follows an automatic advance`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.engine.currentIndex = 2
                player.skips.onTrackReady(2)

                // Act
                player.seeks.seek(190_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(2))
                assertThat(player.repository.positionMs).isEqualTo(190_000L)
            }

        @Test
        fun `is only repositioning when the engine refills its buffer after a seek`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                player.seeks.seek(148_000)

                // Assert
                assertThat(player.seeks.isRepositioning).isTrue()
            }

        @Test
        fun `ends up at the last target when seeks are consecutive`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1)

                // Act
                player.seeks.seek(600_000)
                player.engine.isReady = false
                player.seeks.seek(2_700_000)
                player.seeks.seek(1_200_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentPositionMs).isEqualTo(1_200_000L)
                assertThat(player.repository.positionMs).isEqualTo(1_200_000L)
                assertThat(player.repository.markers).containsExactly(trackId(1), 1_200_000L)
            }

        @Test
        fun `goes back a track with previous when the target is within the threshold`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 120_000)

                // Act
                player.seeks.seek(2_000)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to 0L)
            }

        @Test
        fun `restarts the track with previous when the target is past the threshold`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 1_000)

                // Act
                player.seeks.seek(120_000)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
            }
    }

    @Nested
    inner class TrackEnd {
        @Test
        fun `starts the next track when the end is reached while playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1)

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(2)
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(2))
                assertThat(player.repository.positionMs).isEqualTo(0L)
            }

        @Test
        fun `passes over a damaged track when the end is reached while playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1, damaged = setOf(2))

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(3))
            }

        @Test
        fun `ends the queue when the end of the last track is reached while playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `ends the queue at the current track when the only one left is damaged`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3, damaged = setOf(4))

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(3)
            }

        @Test
        fun `holds the track at its end when it is paused`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1)
                player.engine.isPlaying = false

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                assertThat(player.seeks.isHeldAtEnd).isTrue()
                assertThat(player.engine.currentIndex).isEqualTo(1)
                assertThat(player.repository.positionMs).isEqualTo(END_MS)
            }

        @Test
        fun `starts the next track when playback resumes from the end`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(index = 1)

                // Act
                player.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(2))
            }

        @Test
        fun `ends the queue when playback resumes from the end of the last track`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(index = 4)

                // Act
                player.resume()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `resumes normally when another seek leaves the end`() =
            runTest {
                // Arrange
                val player = pausedAtEnd(index = 1)
                player.seeks.seek(60_000)

                // Act
                player.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(1)
                assertThat(player.engine.currentPositionMs).isEqualTo(60_000L)
            }

        private fun TestScope.pausedAtEnd(index: Int): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index)
            player.engine.isPlaying = false
            player.seeks.seek(END_MS)
            return player
        }
    }

    @Nested
    inner class PodcastListeningPoint {
        @Test
        fun `replaces the listening point when the track is a podcast`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 3, markers = mapOf(trackId(3) to 750_000L))

                // Act
                player.seeks.seek(300_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(3), 300_000L)
            }

        @Test
        fun `saves no listening point when the track is music`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2)

                // Act
                player.seeks.seek(90_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `saves the new point when the podcast is left right after a restart and a seek`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, positionMs = 2_400_000)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Act
                player.seeks.seek(1_000)
                player.engine.currentPositionMs = 2_000
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 2_000L)
            }

        @Test
        fun `keeps the saved point when the end is reached while playing`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, markers = mapOf(trackId(1) to 2_400_000L))

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(trackId(1), 2_400_000L)
            }

        @Test
        fun `saves no point when a podcast without one is taken to its end`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 1, positionMs = 300_000)

                // Act
                player.seeks.seek(END_MS)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `keeps the saved point when the podcast is left from its end`() =
            runTest {
                // Arrange
                val player = podcastPausedAtEnd()

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(2)
                assertThat(player.repository.markers).containsExactly(trackId(1), SAVED_POINT_MS)
            }

        @Test
        fun `keeps the saved point when the podcast is restarted from its end and left`() =
            runTest {
                // Arrange
                val player = podcastPausedAtEnd()
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(2)
                assertThat(player.repository.markers).containsExactly(trackId(1), SAVED_POINT_MS)
            }

        private fun TestScope.podcastPausedAtEnd(): PlayerUnderTest {
            val player = playerUnderTest(mixedQueue, index = 1, markers = mapOf(trackId(1) to SAVED_POINT_MS))
            player.engine.isPlaying = false
            player.seeks.seek(END_MS)
            return player
        }
    }

    @Nested
    inner class NotAdmitted {
        @Test
        fun `does nothing when there is no session`() =
            runTest {
                // Arrange
                val player = playerUnderTest(FakeActivePlaybackDao(emptyList()), index = 0)
                player.engine.isReady = false
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000)

                // Assert
                player.assertUntouched(writes)
            }

        @Test
        fun `does nothing when the queue has ended`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                player.skips.onQueueCompleted(4)
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000)

                // Assert
                player.assertUntouched(writes)
            }

        @Test
        fun `does nothing when the file is not seekable`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.engine.isSeekable = false
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000)

                // Assert
                player.assertUntouched(writes)
            }

        @Test
        fun `does nothing when the duration is unknown`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.engine.durationMs = 0
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000)

                // Assert
                player.assertUntouched(writes)
            }

        @Test
        fun `does nothing when a new track is being prepared`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.engine.isReady = false
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000)

                // Assert
                player.assertUntouched(writes)
            }

        @Test
        fun `does nothing when a skip is in progress`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.skips.skip(NEXT)
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000)

                // Assert
                player.assertUntouched(writes)
            }

        @Test
        fun `drops the order when the track restarted meanwhile`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, positionMs = 120_000)
                val seenPlaythroughId = player.skips.playthroughId
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()
                val writes = player.repository.writeCount

                // Act
                player.seeks.seek(60_000, seenPlaythroughId)

                // Assert
                player.assertUntouched(writes)
            }

        private fun PlayerUnderTest.assertUntouched(writes: Int) {
            assertThat(engine.sought).isEmpty()
            assertThat(repository.writeCount).isEqualTo(writes)
        }
    }

    private companion object {
        const val END_MS = 3_600_000L
        const val SAVED_POINT_MS = 3_300_000L
    }
}
