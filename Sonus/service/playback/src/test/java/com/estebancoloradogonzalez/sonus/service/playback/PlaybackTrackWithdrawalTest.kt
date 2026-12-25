package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Deleting the file of a track that is in the loaded queue (US-038 RN-09), over the real coordinators. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackTrackWithdrawalTest {
    private fun TestScope.withdrawal(): PlaybackTrackWithdrawal {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return PlaybackTrackWithdrawal(
            object : DispatcherProvider {
                override val io: CoroutineDispatcher = dispatcher
                override val default: CoroutineDispatcher = dispatcher
                override val main: CoroutineDispatcher = dispatcher
            },
        )
    }

    /** Sounding at [index]. Each place holds the track of its position, from 1 on, unless [copies] says another. */
    private fun TestScope.session(
        size: Int,
        index: Int,
        copies: Map<Int, Int> = emptyMap(),
        type: ContentType = MUSIC,
        markers: Map<Long, Long> = emptyMap(),
    ): Session {
        val queue = FakeActivePlaybackDao(List(size) { type }, library = listOf(MUSIC))
        queue.copies = copies
        val player = playerUnderTest(queue, index, positionMs = 60_000, markers = markers)
        player.repository.currentQueueItemId = FakeActivePlaybackDao.queueItemId(index)
        return Session(queue, player, withdrawal())
    }

    /** Everything asked for is done, but another app that keeps the audio is still waited for. */
    private fun TestScope.settle() = advanceTimeBy(5_000)

    private suspend fun TestScope.withdrawAndSettle(
        session: Session,
        trackId: Long,
    ): Pair<Long?, String> {
        session.withdraw(trackId)
        settle()
        return session.summary
    }

    @Nested
    inner class Others {
        /** A, B, A, D, E, with B sounding. */
        private fun TestScope.repeated() = session(size = 5, index = 1, copies = mapOf(2 to 0))

        @Test
        fun `takes out every copy and leaves playback alone when it is another track`() =
            runTest {
                // Arrange (QA-05)
                val session = repeated().also { it.player.repeating(RepeatMode.ALL) }
                val run = session.player.skips.playthroughId

                // Act
                val summary = withdrawAndSettle(session, 1)

                // Assert
                assertThat(summary).isEqualTo(2L to "playing")
                assertThat(session.order).containsExactly(2L, 4L, 5L).inOrder()
                assertThat(session.player.engine.currentPositionMs).isEqualTo(60_000L)
                assertThat(session.player.engine.started + session.player.engine.cued).isEmpty()
                assertThat(session.player.skips.playthroughId).isEqualTo(run)
                assertThat(session.player.engine.repeatMode).isEqualTo(RepeatMode.ALL)
                assertThat(session.player.notices).isEmpty()
                assertThat(session.changes).isEqualTo(1)
            }

        @Test
        fun `keeps both orders when it is another track and shuffle is on`() =
            runTest {
                // Arrange (QA-05)
                val session = repeated().also { it.player.shuffled(QueueOrder(listOf(2, 1, 0, 4, 3))) }

                // Act
                session.withdraw(1)
                val shuffled = session.order
                session.player.finishTrack()
                advanceUntilIdle()
                val following = session.summary
                session.player.shuffles.changeTo(isEnabled = false)

                // Assert
                assertThat(shuffled).containsExactly(2L, 5L, 4L).inOrder()
                assertThat(following).isEqualTo(5L to "playing")
                assertThat(session.order).containsExactly(2L, 4L, 5L).inOrder()
            }

        @Test
        fun `counts the pending taps over the reduced queue when it is another track`() =
            runTest {
                // Arrange (QA-22)
                val session = session(size = 4, index = 0)
                repeat(2) { session.player.skips.skip(NEXT) }
                advanceTimeBy(PlayerUnderTest.CHECK_MS / 2)

                // Act
                val summary = withdrawAndSettle(session, 2)

                // Assert
                assertThat(summary).isEqualTo(4L to "playing")
            }

        @Test
        fun `changes nothing in the engine when the track is not in the queue`() =
            runTest {
                // Arrange
                val session = session(size = 3, index = 1)

                // Act
                val summary = withdrawAndSettle(session, FakeActivePlaybackDao.FIRST_LIBRARY_TRACK)

                // Assert
                assertThat(summary).isEqualTo(2L to "playing")
                assertThat(session.player.engine.itemCount).isEqualTo(3)
                assertThat(session.changes).isEqualTo(0)
            }
    }

    @Nested
    inner class Current {
        @Test
        fun `goes to the next track keeping its state when it is the current one`() =
            runTest {
                // Arrange (QA-06, QA-10)
                val states: List<PlayerUnderTest.() -> Unit> =
                    listOf({}, { pause() }, { stops.stop() }, { interrupt() })
                val sessions = states.map { enter -> session(size = 4, index = 1).also { it.player.enter() } }
                settle()

                // Act
                val summaries = sessions.map { withdrawAndSettle(it, 2) }

                // Assert
                assertThat(summaries)
                    .containsExactly(3L to "playing", 3L to "paused", 3L to "stopped", 3L to "interrupted")
                    .inOrder()
                assertThat(sessions.map { it.order }.distinct()).containsExactly(listOf(1L, 3L, 4L))
                assertThat(sessions.map { it.player.skips.displayedPoint.positionMs }.distinct()).containsExactly(0L)
                assertThat(sessions.map { it.savedCurrent() }.distinct()).containsExactly(3L)
                assertThat(sessions.map { it.player.repository.positionMs }.distinct()).containsExactly(0L)
                assertThat(sessions[2].player.repository.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
                assertThat(sessions.flatMap { it.player.notices }).isEmpty()
            }

        @Test
        fun `sounds only once the other app finishes when it was interrupted`() =
            runTest {
                // Arrange (QA-06)
                val session = session(size = 4, index = 1)
                session.player.interrupt()
                val whileInterrupted = withdrawAndSettle(session, 2)

                // Act
                session.player.endInterruption()
                advanceUntilIdle()

                // Assert
                assertThat(whileInterrupted).isEqualTo(3L to "interrupted")
                assertThat(session.player.engine.claimCount).isEqualTo(0)
                assertThat(session.summary).isEqualTo(3L to "playing")
            }

        @Test
        fun `sounds within a second when it was playing`() =
            runTest {
                // Arrange (QA-06)
                val session = session(size = 4, index = 1)

                // Act
                session.withdraw(2)
                advanceTimeBy(999)

                // Assert
                assertThat(session.summary).isEqualTo(3L to "playing")
            }

        @Test
        fun `stays stopped at the next track when the queue had ended`() =
            runTest {
                // Arrange (QA-06)
                val session = session(size = 1, index = 0)
                val added = FakeActivePlaybackDao.FIRST_LIBRARY_TRACK
                session.player.finishTrack()
                advanceUntilIdle()
                session.player.enqueues.enqueue(PlayerCommand.Enqueue(added, EnqueueMode.APPEND))

                // Act
                val summary = withdrawAndSettle(session, 1)

                // Assert
                assertThat(summary).isEqualTo(added to "stopped")
                assertThat(session.savedCurrent()).isEqualTo(added)
            }

        @Test
        fun `never tries another copy of the track when it is the current one`() =
            runTest {
                // Arrange (QA-07)
                val session = session(size = 3, index = 0, copies = mapOf(1 to 0))

                // Act
                val summary = withdrawAndSettle(session, 1)

                // Assert
                assertThat(summary).isEqualTo(3L to "playing")
                assertThat(session.order).containsExactly(3L)
                assertThat(session.player.engine.cued.distinct()).containsExactly(2, 0)
            }

        @Test
        fun `repeats the next track when one track repeats`() =
            runTest {
                // Arrange (QA-07)
                val session = session(size = 2, index = 0).also { it.player.repeating(RepeatMode.ONE) }
                session.withdraw(1)
                advanceUntilIdle()

                // Act
                session.player.finishTrack()
                advanceUntilIdle()

                // Assert
                assertThat(session.summary).isEqualTo(2L to "playing")
            }

        @Test
        fun `goes on from the first track when it is the last one and the queue repeats`() =
            runTest {
                // Arrange (QA-07)
                val session = session(size = 2, index = 1).also { it.player.repeating(RepeatMode.ALL) }

                // Act
                val summary = withdrawAndSettle(session, 2)

                // Assert
                assertThat(summary).isEqualTo(1L to "playing")
            }

        @Test
        fun `ends the queue at the previous track when it is the last one`() =
            runTest {
                // Arrange (QA-07)
                val session = session(size = 3, index = 2)

                // Act
                val summary = withdrawAndSettle(session, 3)

                // Assert
                assertThat(summary).isEqualTo(2L to "ended")
                assertThat(session.savedCurrent()).isEqualTo(2L)
                assertThat(session.player.repository.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
            }

        @Test
        fun `closes the session when every place is of that track`() =
            runTest {
                // Arrange (QA-08, QA-10)
                val states: List<PlayerUnderTest.() -> Unit> = listOf({}, { pause() }, { stops.stop() })
                val sessions =
                    states.map { enter ->
                        session(size = 2, index = 0, copies = mapOf(1 to 0)).also {
                            it.player.repeating(RepeatMode.ALL)
                            it.player.enter()
                        }
                    }

                // Act
                val summaries = sessions.map { withdrawAndSettle(it, 1) }

                // Assert
                assertThat(summaries.distinct()).containsExactly(null to "closed")
                assertThat(sessions.map { it.player.skips.closure.areControlsWithdrawn }.distinct())
                    .containsExactly(true)
                assertThat(sessions.map { it.changes }.distinct()).containsExactly(1)
            }

        @Test
        fun `starts the next podcast at its listening point and saves no other when the current one is deleted`() =
            runTest {
                // Arrange (QA-22)
                val session =
                    session(size = 2, index = 0, type = PODCAST, markers = mapOf(2L to 120_000L))

                // Act
                val summary = withdrawAndSettle(session, 1)

                // Assert
                assertThat(summary).isEqualTo(2L to "playing")
                assertThat(session.player.engine.currentPositionMs).isEqualTo(120_000L)
                assertThat(session.player.repository.markers).containsExactly(2L, 120_000L)
            }
    }

    @Nested
    inner class Purging {
        @Test
        fun `keeps playing the track in its queue when the library fails`() =
            runTest {
                // Arrange (QA-13)
                val session = session(size = 2, index = 0)

                // Act
                val error = runCatching { session.withdrawal.withdraw(1) { error("full") } }.exceptionOrNull()
                advanceUntilIdle()

                // Assert
                assertThat(error).isInstanceOf(IllegalStateException::class.java)
                assertThat(session.summary).isEqualTo(1L to "playing")
                assertThat(session.order).containsExactly(1L, 2L).inOrder()
                assertThat(session.withdrawal.queueLock.isLocked).isFalse()
            }

        @Test
        fun `follows the track that is playing after the purge when playback moved meanwhile`() =
            runTest {
                // Arrange
                val session = session(size = 3, index = 0)

                // Act
                session.withdrawal.withdraw(2) {
                    session.player.finishTrack()
                    session.queue.purgeTrack(2)
                }
                advanceUntilIdle()

                // Assert
                assertThat(session.summary).isEqualTo(3L to "playing")
            }

        @Test
        fun `restores the session without the track when it is restored meanwhile`() =
            runTest {
                // Arrange (QA-18)
                val queue = FakeActivePlaybackDao(List(3) { MUSIC })
                val repository = FakeSessionRepository(queue = queue)
                repository.persistPause(positionMs = 60_000, podcastTrackId = null)
                repository.currentQueueItemId = FakeActivePlaybackDao.queueItemId(1)
                val withdrawal = withdrawal()
                val player = reopenedPlayer(queue, repository, queueLock = withdrawal.queueLock)
                val session = Session(queue, player, withdrawal)

                // Act - the library also moves the saved session to the next place
                launch {
                    withdrawal.withdraw(2) {
                        delay(500)
                        queue.purgeTrack(2)
                        repository.currentQueueItemId = FakeActivePlaybackDao.queueItemId(2)
                        repository.positionMs = 0
                    }
                }
                advanceTimeBy(100)
                player.restores.restore(isWanted = { true })
                advanceUntilIdle()

                // Assert
                assertThat(session.summary).isEqualTo(3L to "paused")
                assertThat(session.order).containsExactly(1L, 3L).inOrder()
            }

        @Test
        fun `only changes the library when the engine is gone`() =
            runTest {
                // Arrange
                val session = session(size = 2, index = 0)

                // Act
                session.withdrawal.withdraw(1) {
                    session.queue.purgeTrack(1)
                    session.withdrawal.detach()
                }
                session.withdraw(2)

                // Assert
                assertThat(session.queue.activeQueue()).isEmpty()
                assertThat(session.player.engine.itemCount).isEqualTo(2)
            }
    }

    /** A queue whose places hold some tracks, maybe repeated, and what was told about it. */
    private class Session(
        val queue: FakeActivePlaybackDao,
        val player: PlayerUnderTest,
        val withdrawal: PlaybackTrackWithdrawal,
    ) {
        var changes = 0

        init {
            withdrawal.attach(player.removals) { changes++ }
        }

        val current: Long?
            get() = player.loadedQueue.trackIdAt(player.skips.displayedPoint.index)

        val status: String
            get() =
                when {
                    player.engine.itemCount == 0 -> "closed"
                    player.skips.closure.isQueueEnded -> "ended"
                    player.skips.closure.stoppedAt != null -> "stopped"
                    player.skips.isNavigating -> "preparing"
                    player.engine.isInterrupted -> "interrupted"
                    player.engine.isPlaying && !player.engine.isSilent -> "playing"
                    else -> "paused"
                }

        val summary: Pair<Long?, String>
            get() = current to status

        /** Tracks of the engine in the order they play. */
        val order: List<Long>
            get() = player.loadedQueue.entriesIn(player.engine.order).map { it.trackId }

        suspend fun savedCurrent(): Long? =
            queue.activeQueue().firstOrNull { it.queueItemId == player.repository.currentQueueItemId }?.trackId

        suspend fun withdraw(trackId: Long) = withdrawal.withdraw(trackId) { queue.purgeTrack(trackId) }
    }
}
