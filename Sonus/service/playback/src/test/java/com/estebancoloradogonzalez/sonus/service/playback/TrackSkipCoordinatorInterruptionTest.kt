package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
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
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Orders and changes of track while another app has the audio (US-027). P2 is at index 1 and sounds at 1:14. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackSkipCoordinatorInterruptionTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val podcastQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))

    private fun TestScope.waiting(
        queue: FakeActivePlaybackDao = albumQueue,
        index: Int = 1,
        positionMs: Long = 74_000,
        damaged: Set<Int> = emptySet(),
    ): PlayerUnderTest {
        val player = playerUnderTest(queue, index, positionMs, damaged)
        player.interrupt()
        runCurrent()
        return player
    }

    private fun PlayerUnderTest.assertPausedAt(index: Int) {
        assertThat(engine.isPlaying).isFalse()
        assertThat(engine.currentIndex).isEqualTo(index)
        assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(index))
        assertThat(repository.positionMs).isEqualTo(0L)
        assertThat(repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
    }

    @Nested
    inner class Granted {
        @Test
        fun `sounds and claims the audio only once when a skip is requested`() =
            runTest {
                // Arrange
                val forward = waiting()
                val back = waiting()

                // Act
                forward.skips.skip(NEXT)
                back.skips.skip(PREVIOUS)
                advanceTimeBy(SETTLE_MS)

                // Assert
                assertThat(forward.engine.started).containsExactly(2 to 0L)
                assertThat(back.engine.started).containsExactly(1 to 0L)
                assertThat(listOf(forward, back).map { it.engine.isPlaying }).containsExactly(true, true)
                assertThat(listOf(forward, back).map { it.engine.claimCount }).containsExactly(1, 1)
                assertThat(listOf(forward, back).map { it.rejectedCount }).containsExactly(0, 0)
            }

        @Test
        fun `does not claim the audio when the queue ends`() =
            runTest {
                // Arrange
                val player = waiting(index = 4)

                // Act
                player.skips.skip(NEXT)
                player.skips.onScreenOrder()
                advanceTimeBy(SETTLE_MS)

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.claimCount).isEqualTo(0)
                assertThat(player.rejectedCount).isEqualTo(0)
            }
    }

    @Nested
    inner class Rejected {
        private fun TestScope.duringCall(
            queue: FakeActivePlaybackDao = albumQueue,
            positionMs: Long = 74_000,
        ): PlayerUnderTest = waiting(queue, positionMs = positionMs).apply { engine.rejectsAudio = true }

        @Test
        fun `leaves the destination paused and does not sound later when a skip is requested`() =
            runTest {
                // Arrange
                val player = duringCall()

                // Act
                player.skips.skip(NEXT)
                advanceTimeBy(SETTLE_MS)
                player.engine.rejectsAudio = false
                player.endInterruption()

                // Assert
                player.assertPausedAt(2)
            }

        @Test
        fun `tells it once when a burst was given on a screen`() =
            runTest {
                // Arrange
                val player = duringCall()

                // Act
                repeat(3) {
                    player.skips.skip(NEXT)
                    player.skips.onScreenOrder()
                }
                advanceTimeBy(SETTLE_MS)

                // Assert
                assertThat(player.rejectedCount).isEqualTo(1)
                player.assertPausedAt(4)
            }

        @Test
        fun `tells nothing when the order did not come from a screen`() =
            runTest {
                // Arrange
                val player = duringCall()

                // Act
                player.skips.skip(NEXT)
                advanceTimeBy(SETTLE_MS)

                // Assert
                assertThat(player.rejectedCount).isEqualTo(0)
            }

        @Test
        fun `saves the listening point when a podcast is left`() =
            runTest {
                // Arrange
                val player = duringCall(podcastQueue, positionMs = 2_400_000)

                // Act
                player.skips.skip(NEXT)
                advanceTimeBy(SETTLE_MS)

                // Assert
                assertThat(player.repository.markers[trackId(1)]).isEqualTo(2_400_000L)
            }

        @Test
        fun `keeps the controls withdrawn when a stopped session is resumed`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1, positionMs = 74_000)
                player.stops.stop()
                player.engine.rejectsAudio = true

                // Act
                player.stops.resume()
                player.skips.onScreenOrder()
                advanceTimeBy(SETTLE_MS)

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.repository.positionMs).isEqualTo(74_000L)
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
                assertThat(player.rejectedCount).isEqualTo(1)
                assertThat(player.skips.closure.areControlsWithdrawn).isTrue()
            }
    }

    @Nested
    inner class ChangesWithoutAnOrder {
        @Test
        fun `keeps waiting at the track that follows when the current one is removed or taken to its end`() =
            runTest {
                // Arrange
                val removing = waiting(FakeActivePlaybackDao(List(5) { MUSIC }))
                val seeking = waiting()

                // Act
                removing.removals.remove(PlayerCommand.RemoveFromQueue(queueItemId(1)))
                seeking.seeks.seek(seeking.engine.durationMs)
                advanceTimeBy(SETTLE_MS)
                val players = listOf(removing, seeking)
                val waiting = players.map { it.interruptions.isWaiting }
                val claims = players.map { it.engine.claimCount }
                players.forEach { it.endInterruption() }

                // Assert
                assertThat(waiting).containsExactly(true, true)
                assertThat(claims).containsExactly(0, 0)
                assertThat(players.map { it.engine.isPlaying }).containsExactly(true, true)
                assertThat(players.map { it.repository.currentQueueItemId })
                    .containsExactly(queueItemId(2), queueItemId(2))
            }

        @Test
        fun `ends the queue when its last track is taken to its end`() =
            runTest {
                // Arrange
                val player = waiting(index = 4)

                // Act
                player.seeks.seek(player.engine.durationMs)
                runCurrent()
                player.endInterruption()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.isPlaying).isFalse()
            }

        @Test
        fun `closes the session when its only track is removed`() =
            runTest {
                // Arrange
                val player = waiting(FakeActivePlaybackDao(listOf(MUSIC)), index = 0)

                // Act
                player.removals.remove(PlayerCommand.RemoveFromQueue(queueItemId(0)))
                player.endInterruption()

                // Assert
                assertThat(player.engine.itemCount).isEqualTo(0)
                assertThat(player.engine.isPlaying).isFalse()
            }

        @Test
        fun `keeps waiting when the position or the modes change`() =
            runTest {
                // Arrange
                val player = waiting()

                // Act
                player.seeks.seek(120_000)
                player.shuffleInto(QueueOrder(listOf(1, 0, 2, 3, 4)))
                player.repeats.changeTo(RepeatMode.ALL)
                runCurrent()
                val isWaiting = player.interruptions.isWaiting
                player.endInterruption()

                // Assert
                assertThat(isWaiting).isTrue()
                assertThat(player.engine.claimCount).isEqualTo(0)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.engine.currentPositionMs).isEqualTo(120_000L)
            }

        @Test
        fun `ends up paused at the next track when the one that follows is damaged`() =
            runTest {
                // Arrange
                val player = waiting(damaged = setOf(2))

                // Act
                player.seeks.seek(player.engine.durationMs)
                advanceTimeBy(SETTLE_MS)
                player.endInterruption()

                // Assert
                player.assertPausedAt(3)
                assertThat(player.engine.claimCount).isEqualTo(0)
            }
    }

    private companion object {
        /** More than enough for a burst to settle. */
        const val SETTLE_MS = 1_000L
    }
}
