package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Where a podcast starts and what happens once it ends (US-024). The queue is M1, P, M2 and P was left at 40:00. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackSkipCoordinatorPodcastTest {
    private val queue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))
    private val markers = mapOf(P to POINT_MS)

    private fun TestScope.finishTrack(player: PlayerUnderTest) {
        player.finishTrack()
        advanceUntilIdle()
    }

    private fun TestScope.skipBack(player: PlayerUnderTest) {
        player.skips.skip(PREVIOUS)
        advanceUntilIdle()
    }

    @Nested
    inner class ReachedByTheQueue {
        @Test
        fun `starts at its listening point when the previous track ends`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, markers = markers)

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.engine.started).containsExactly(1 to POINT_MS)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.engine.isSilent).isFalse()
                assertThat(player.repository.positionMs).isEqualTo(POINT_MS)
                assertThat(currentTime).isLessThan(1_000L)
            }

        @Test
        fun `is silent and already shows its listening point when it is being prepared`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, markers = markers)

                // Act
                player.finishTrack()

                // Assert
                assertThat(player.engine.isSilent).isTrue()
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.skips.displayedPoint.index).isEqualTo(1)
                assertThat(player.skips.displayedPoint.positionMs).isEqualTo(POINT_MS)
            }

        @Test
        fun `starts at its listening point when it follows in the shuffled order`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(queue, index = 2, markers = markers).shuffled(QueueOrder(listOf(2, 1, 0)))

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.engine.started).containsExactly(1 to POINT_MS)
            }

        @Test
        fun `starts at its listening point when the previous track fails`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, markers = markers)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to POINT_MS)
            }

        @Test
        fun `starts at its listening point when a track fails while going back`() =
            runTest {
                // Arrange
                val podcastFirst = FakeActivePlaybackDao(listOf(PODCAST, MUSIC, MUSIC))
                val points = mapOf(trackId(0) to POINT_MS)
                val player = playerUnderTest(podcastFirst, index = 2, damaged = setOf(1), markers = points)

                // Act
                skipBack(player)

                // Assert
                assertThat(player.engine.started).containsExactly(0 to POINT_MS)
            }

        @Test
        fun `starts at its listening point when the whole queue starts again`() =
            runTest {
                // Arrange
                val podcastFirst = FakeActivePlaybackDao(listOf(PODCAST, MUSIC))
                val points = mapOf(trackId(0) to POINT_MS)
                val player = playerUnderTest(podcastFirst, index = 1, markers = points).repeating(RepeatMode.ALL)

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.engine.started).containsExactly(0 to POINT_MS)
            }

        @Test
        fun `starts at its listening point when the stopped track can no longer be played`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, positionMs = 60_000, markers = markers)
                player.stops.stop()
                player.engine.damaged = setOf(0)

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to POINT_MS)
                assertThat(player.repository.positionMs).isEqualTo(POINT_MS)
            }

        @Test
        fun `lets the engine go on without a gap when what follows starts from the beginning`() =
            runTest {
                // Arrange
                val beforeMusic = playerUnderTest(queue, index = 1, markers = markers)
                val beforePodcast = playerUnderTest(queue, index = 0)

                // Act
                listOf(beforeMusic, beforePodcast).forEach { finishTrack(it) }

                // Assert
                assertThat(beforeMusic.engine.cued + beforePodcast.engine.cued).isEmpty()
                beforeMusic.assertSoundsFromStart(2)
                beforePodcast.assertSoundsFromStart(1)
            }

        @Test
        fun `goes on with the following track when it is damaged`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, damaged = setOf(1), markers = markers)

                // Act
                finishTrack(player)

                // Assert
                player.assertSoundsFromStart(2)
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `waits paused when playback is interrupted while it is being prepared`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, markers = markers)
                player.finishTrack()

                // Act
                player.skips.onPlayRequestChanged(isRequested = false)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.engine.currentPositionMs).isEqualTo(POINT_MS)
            }

        @Test
        fun `is left for the following track when next is requested while it is being prepared`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, markers = markers)
                player.finishTrack()

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `ends the queue when every podcast starts to sound and then fails`() =
            runTest {
                // Arrange
                val podcasts = FakeActivePlaybackDao(List(3) { PODCAST })
                val points = List(3) { trackId(it) to POINT_MS }.toMap()
                val player = playerUnderTest(podcasts, index = 0, markers = points).repeating(RepeatMode.ALL)

                // Act
                repeat(3) {
                    player.failTrack()
                    advanceUntilIdle()
                }

                // Assert
                assertThat(player.engine.started.map { it.first }).containsExactly(1, 2).inOrder()
                assertThat(player.skips.closure.isQueueEnded).isTrue()
            }
    }

    @Nested
    inner class Finished {
        @Test
        fun `forgets its listening point and goes on when it ends`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, markers = markers)

                // Act
                finishTrack(player)

                // Assert
                player.assertSoundsFromStart(2)
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `forgets its listening point when it ends the queue`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, markers = markers).shuffled(QueueOrder(listOf(0, 2, 1)))

                // Act
                finishTrack(player)

                // Assert
                player.assertStoppedAt(1)
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `forgets a protected listening point when it ends after a restart`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = POINT_MS, markers = markers)
                skipBack(player)

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `starts again from zero when it is the only one that repeats`() =
            runTest {
                // Arrange
                val single = FakeActivePlaybackDao(listOf(PODCAST))
                val points = mapOf(trackId(0) to POINT_MS)
                val players =
                    listOf(RepeatMode.ONE, RepeatMode.ALL).map {
                        playerUnderTest(single, index = 0, markers = points).repeating(it)
                    }

                // Act
                players.forEach { finishTrack(it) }

                // Assert
                players.forEach { it.assertSoundsFromStart(0) }
                assertThat(players.flatMap { it.repository.markers.keys }).isEmpty()
            }

        @Test
        fun `keeps its listening point when it fails halfway`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = 2_405_000, markers = markers)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `is not saved again when a save was in progress as it ended`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = 3_590_000, markers = markers)
                player.repository.savingMs = 100
                player.points.onInterrupted()

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `starts its other copy from zero when the first one ends`() =
            runTest {
                // Arrange
                val player = playerWithTwoCopies()

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(2)
                assertThat(player.engine.currentPositionMs).isEqualTo(0L)
            }

        @Test
        fun `starts its other copy where the first one is left when next is requested`() =
            runTest {
                // Arrange
                val player = playerWithTwoCopies()
                player.engine.currentPositionMs = 2_700_000

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 2_700_000L)
            }

        private suspend fun TestScope.playerWithTwoCopies(): PlayerUnderTest {
            val player = playerUnderTest(queue, index = 1, positionMs = POINT_MS, markers = markers)
            player.enqueues.enqueue(PlayerCommand.Enqueue(P, EnqueueMode.PLAY_NEXT))
            return player
        }
    }

    @Nested
    inner class UnusablePoint {
        @Test
        fun `starts from zero when the point is beyond the end of the file`() =
            runTest {
                // Arrange
                val points = listOf(DURATION_MS, 4_200_000L)
                val skipped = points.map { playerUnderTest(queue, index = 0, markers = mapOf(P to it)) }
                val finished = points.map { playerUnderTest(queue, index = 0, markers = mapOf(P to it)) }
                val players = skipped + finished

                // Act
                skipped.forEach { it.skips.skip(NEXT) }
                finished.forEach { it.finishTrack() }
                advanceUntilIdle()
                players.forEach { it.skips.onTrackReady(1) }

                // Assert
                players.forEach { it.assertSoundsFromStart(1) }
            }

        @Test
        fun `starts from zero when a new queue is loaded beyond the end of the file`() =
            runTest {
                // Arrange
                val player = loadedAt(DURATION_MS)

                // Act
                player.skips.onTrackReady(1)

                // Assert
                player.assertSoundsFromStart(1)
            }

        @Test
        fun `starts from zero when it is resumed beyond the end of the file`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = POINT_MS)
                player.stops.stop()
                player.stops.resume()
                advanceUntilIdle()
                player.engine.durationMs = 1_800_000

                // Act
                player.skips.onTrackReady(1)

                // Assert
                player.assertSoundsFromStart(1)
            }

        @Test
        fun `does not count as finished when the file ends before it is confirmed`() =
            runTest {
                // Arrange
                val player = loadedAt(DURATION_MS)
                player.engine.isPlaying = false

                // Act
                player.skips.onTrackCompleted(1)

                // Assert
                player.assertSoundsFromStart(1)
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `starts from zero when the file does not allow seeking`() =
            runTest {
                // Arrange
                val player = loadedAt(POINT_MS)
                player.engine.isSeekable = false

                // Act
                player.skips.onTrackReady(1)

                // Assert
                player.assertSoundsFromStart(1)
            }

        @Test
        fun `keeps the start and lets the engine go on when the file confirms it`() =
            runTest {
                // Arrange
                val player = loadedAt(POINT_MS)
                val waitedForTheFile = player.engine.endsWithCurrent

                // Act
                player.skips.onTrackReady(1)
                player.skips.updateEnd()

                // Assert
                assertThat(waitedForTheFile).isTrue()
                assertThat(player.engine.endsWithCurrent).isFalse()
                assertThat(player.engine.started).isEmpty()
            }

        private fun TestScope.loadedAt(positionMs: Long): PlayerUnderTest {
            val player = playerUnderTest(queue, index = 1, positionMs = positionMs, markers = markers)
            player.skips.onSessionLoaded(1, RepeatMode.OFF, positionMs)
            return player
        }
    }

    private companion object {
        val P = trackId(1)
        const val POINT_MS = 2_400_000L
        const val DURATION_MS = 3_600_000L
    }
}
