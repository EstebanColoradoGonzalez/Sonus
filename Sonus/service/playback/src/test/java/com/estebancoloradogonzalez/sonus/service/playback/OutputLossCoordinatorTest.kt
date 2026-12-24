package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** P2, at index 1, sounds at 1:14 unless a test says otherwise. */
@OptIn(ExperimentalCoroutinesApi::class)
class OutputLossCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val podcastQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))
    private val savedPoint = mapOf(trackId(1) to POINT_MS)

    private fun TestScope.albumAt(
        index: Int = 1,
        positionMs: Long = CUT_MS,
    ): PlayerUnderTest = playerUnderTest(albumQueue, index, positionMs)

    private fun PlayerUnderTest.assertPausedAt(
        index: Int,
        positionMs: Long = 0L,
    ) {
        assertThat(engine.isPlaying).isFalse()
        assertThat(engine.currentIndex).isEqualTo(index)
        assertThat(engine.currentPositionMs).isEqualTo(positionMs)
        assertThat(repository.positionMs).isEqualTo(positionMs)
        assertThat(repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
    }

    @Nested
    inner class WhileSounding {
        @Test
        fun `saves the session paused at the cut when the output is lost`() =
            runTest {
                // Arrange
                val player = albumAt()

                // Act
                player.unplug()
                runCurrent()

                // Assert
                player.assertPausedAt(index = 1, positionMs = CUT_MS)
            }

        @Test
        fun `lets the audio go when the output is lost`() =
            runTest {
                // Arrange
                val player = albumAt()

                // Act
                player.unplug()

                // Assert
                assertThat(player.engine.releaseCount).isEqualTo(1)
            }

        @Test
        fun `stays paused when time goes by without an order`() =
            runTest {
                // Arrange
                val player = albumAt()

                // Act
                player.unplug()
                advanceTimeBy(600_000)

                // Assert
                player.assertPausedAt(index = 1, positionMs = CUT_MS)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `sounds the next track when it is requested afterwards`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.unplug()

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
            }

        @Test
        fun `saves the listening point when a podcast sounds`() =
            runTest {
                // Arrange
                val player = playerUnderTest(podcastQueue, index = 1, positionMs = POINT_MS)

                // Act
                player.unplug()
                runCurrent()

                // Assert
                player.assertPausedAt(index = 1, positionMs = POINT_MS)
                assertThat(player.repository.markers).isEqualTo(savedPoint)
            }

        @Test
        fun `keeps the previous listening point only when the podcast was restarted up to three seconds ago`() =
            runTest {
                // Arrange
                val positions = listOf(2_000L, 5_000L)
                val players = positions.map { restartedPodcastAt(it) }

                // Act
                players.forEach { it.unplug() }
                runCurrent()

                // Assert
                assertThat(players.map { it.repository.positionMs }).isEqualTo(positions)
                assertThat(players.map { it.repository.markers[trackId(1)] })
                    .containsExactly(POINT_MS, 5_000L)
                    .inOrder()
            }

        private fun TestScope.restartedPodcastAt(positionMs: Long): PlayerUnderTest {
            val player = playerUnderTest(podcastQueue, index = 1, positionMs = POINT_MS)
            player.skips.skip(PREVIOUS)
            advanceTimeBy(SETTLE_MS)
            player.sound()
            player.engine.currentPositionMs = positionMs
            return player
        }
    }

    @Nested
    inner class WhileInterrupted {
        @Test
        fun `finishes the wait when the output is lost`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.interrupt()

                // Act
                player.unplug()
                val isWaiting = player.interruptions.isWaiting
                advanceTimeBy(30_000)
                player.endInterruption()

                // Assert
                assertThat(isWaiting).isFalse()
                assertThat(player.engine.releaseCount).isEqualTo(1)
                player.assertPausedAt(index = 1, positionMs = CUT_MS)
            }
    }

    @Nested
    inner class NothingSounding {
        @Test
        fun `changes nothing when the session is paused, held at its end, stopped, ended or closed`() =
            runTest {
                // Arrange
                val paused = albumAt().apply { pause() }
                val heldAtEnd =
                    albumAt().apply {
                        pause()
                        seeks.seek(engine.durationMs)
                    }
                val stopped = albumAt().apply { stops.stop() }
                val ended = albumAt(index = 4).apply { finishTrack() }
                val closed = playerUnderTest(FakeActivePlaybackDao(emptyList()), 0).apply { engine.isPlaying = false }
                val players = listOf(paused, heldAtEnd, stopped, ended, closed)
                runCurrent()
                val before = players.map { it.summary() }

                // Act
                players.forEach { it.unplug() }
                advanceUntilIdle()

                // Assert
                assertThat(players.map { it.summary() }).isEqualTo(before)
            }

        private fun PlayerUnderTest.summary(): List<Any?> =
            listOf(
                engine.isPlaying,
                engine.currentIndex,
                engine.currentPositionMs,
                skips.closure.isOpen,
                repository.writeCount,
            )
    }

    @Nested
    inner class WhilePreparing {
        @Test
        fun `leaves the first track of a queue paused at its start when the output is lost`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.loadAnotherQueue(damaged = emptySet())

                // Act
                player.unplug()
                advanceUntilIdle()

                // Assert
                player.assertPausedAt(index = 0)
            }

        @Test
        fun `leaves the next track paused when the one being prepared is damaged`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.loadAnotherQueue(damaged = setOf(0))

                // Act
                player.unplug()
                advanceUntilIdle()

                // Assert
                player.assertPausedAt(index = 1)
                assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(1))
            }

        @Test
        fun `ends the queue when every track is damaged`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.loadAnotherQueue(damaged = setOf(0, 1, 2, 3, 4))

                // Act
                player.unplug()
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.closure.isQueueEnded).isTrue()
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
            }

        @Test
        fun `leaves a podcast paused at its listening point when it follows a finished track`() =
            runTest {
                // Arrange
                val player = playerUnderTest(podcastQueue, index = 0, markers = savedPoint)
                player.finishTrack()

                // Act
                player.unplug()
                advanceUntilIdle()

                // Assert
                player.assertPausedAt(index = 1, positionMs = POINT_MS)
                assertThat(player.repository.markers).isEqualTo(savedPoint)
            }

        @Test
        fun `counts every loss when nothing sounds yet`() =
            runTest {
                // Arrange
                val player = albumAt().apply { pause() }
                val before = player.outputLosses.lossCount

                // Act
                repeat(2) { player.unplug() }

                // Assert
                assertThat(player.outputLosses.lossCount).isEqualTo(before + 2)
            }
    }

    @Nested
    inner class DuringABurst {
        /** Skips in [directions] and loses the output before the destination sounds. */
        private fun TestScope.unplugAfter(
            player: PlayerUnderTest,
            vararg directions: SkipDirection,
        ): PlayerUnderTest {
            directions.forEach(player.skips::skip)
            runCurrent()
            player.unplug()
            advanceTimeBy(SETTLE_MS)
            return player
        }

        @Test
        fun `leaves the destination paused when the burst began playing or paused`() =
            runTest {
                // Arrange
                val players = listOf(albumAt(), albumAt().apply { pause() })

                // Act
                players.forEach { unplugAfter(it, NEXT, NEXT) }

                // Assert
                players.forEach {
                    it.assertPausedAt(index = 3)
                    assertThat(it.repository.currentQueueItemId).isEqualTo(queueItemId(3))
                }
            }

        @Test
        fun `leaves the previous track paused when going back`() =
            runTest {
                // Arrange
                val player = albumAt(positionMs = 1_000)

                // Act
                unplugAfter(player, PREVIOUS)

                // Assert
                player.assertPausedAt(index = 0)
            }

        @Test
        fun `ends the queue when there is no next track`() =
            runTest {
                // Arrange
                val player = albumAt(index = 4)

                // Act
                unplugAfter(player, NEXT)

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.isPlaying).isFalse()
            }

        @Test
        fun `keeps the listening point when a podcast is left or reached`() =
            runTest {
                // Arrange
                val leaving = playerUnderTest(podcastQueue, index = 1, positionMs = POINT_MS)
                val reaching = playerUnderTest(podcastQueue, index = 0, markers = savedPoint)

                // Act
                listOf(leaving, reaching).forEach { unplugAfter(it, NEXT) }

                // Assert
                leaving.assertPausedAt(index = 2)
                reaching.assertPausedAt(index = 1, positionMs = POINT_MS)
                assertThat(listOf(leaving, reaching).map { it.repository.markers })
                    .containsExactly(savedPoint, savedPoint)
            }

        @Test
        fun `sounds the destination when another skip arrives after the loss`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.skips.skip(NEXT)
                player.unplug()

                // Act
                player.skips.skip(NEXT)
                advanceTimeBy(SETTLE_MS)

                // Assert
                player.assertSoundsFromStart(3)
            }

        @Test
        fun `leaves the destination paused when the output is lost for the second time`() =
            runTest {
                // Arrange
                val player = albumAt()
                player.unplug()

                // Act
                unplugAfter(player, NEXT)

                // Assert
                player.assertPausedAt(index = 2)
                assertThat(player.engine.releaseCount).isEqualTo(2)
            }
    }

    private companion object {
        const val CUT_MS = 74_000L
        const val POINT_MS = 2_400_000L

        /** More than enough for a burst to settle. */
        const val SETTLE_MS = 1_000L
    }
}
