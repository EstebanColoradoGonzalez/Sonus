package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode.APPEND
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode.PLAY_NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Moving tracks over the real coordinators (US-022). Tracks are named by their id: P1 to P5 are 1 to 5, and X comes
 * from the library.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackReorderCoordinatorTest {
    private class Session(
        val queue: FakeActivePlaybackDao,
        val player: PlayerUnderTest,
    ) {
        val closure = player.skips.closure

        val status: String
            get() =
                when {
                    closure.isQueueEnded -> "ended"
                    closure.stoppedAt != null -> "stopped"
                    player.engine.isPlaying -> "playing"
                    else -> "paused"
                }

        /** Whether "next" is offered once the queue has ended, as the surfaces are told. */
        suspend fun canContinue(): Boolean {
            val items = player.loadedQueue.items()
            return player.skips.followingAfterEnd.any { items[it]?.availability?.name == "AVAILABLE" }
        }

        private suspend fun trackOf(queueItemId: Long?): Long? =
            queue.activeQueue().firstOrNull { it.queueItemId == queueItemId }?.trackId

        private suspend fun visibleIds(): List<Long> {
            val saved = queue.activeQueue().map { it.queueItemId }
            return player.loadedQueue.entriesIn(
                player.engine.order,
            ).mapNotNull { it.queueItemId }.filter(saved::contains)
        }

        /** What the Listener sees, in the order it plays. */
        suspend fun order(): List<Long?> = visibleIds().map { trackOf(it) }

        suspend fun current(): Long? =
            trackOf(player.loadedQueue.entries.orEmpty().getOrNull(player.skips.displayedPoint.index)?.queueItemId)

        /** Leaves the track at [from] of the list in the place [to]. */
        suspend fun move(
            from: Int,
            to: Int,
        ): OperationResult<Unit> {
            val ids = visibleIds()
            val ordered = (ids - ids[from]).toMutableList().apply { add(to, ids[from]) }
            return player.reorders.reorder(PlayerCommand.ReorderQueue(ordered, ids[from]))
        }

        suspend fun saved(ids: List<Long>?): List<Long?> = ids.orEmpty().map { trackOf(it) }
    }

    private fun TestScope.session(
        index: Int,
        size: Int = 5,
        positionMs: Long = 0,
        unsupported: Set<Int> = emptySet(),
        damaged: Set<Int> = emptySet(),
    ): Session {
        val queue = FakeActivePlaybackDao(List(size) { MUSIC }, unsupported, library = listOf(MUSIC))
        val player = playerUnderTest(queue, index, positionMs, damaged)
        player.repository.currentQueueItemId = FakeActivePlaybackDao.queueItemId(index)
        return Session(queue, player)
    }

    private fun TestScope.endedSession(
        mode: RepeatMode = RepeatMode.OFF,
        unsupported: Set<Int> = emptySet(),
    ): Session {
        val session = session(index = 4, unsupported = unsupported)
        session.player.finishTrack()
        advanceUntilIdle()
        session.player.repeating(mode)
        return session
    }

    /** The track that sounds after [action], or `null` when none does. */
    private suspend fun TestScope.trackAfter(
        session: Session,
        action: PlayerUnderTest.() -> Unit,
    ): Long? {
        session.player.action()
        advanceUntilIdle()
        return session.current().takeIf { session.status == "playing" }
    }

    private fun PlayerUnderTest.next() = skips.skip(NEXT)

    private fun PlayerUnderTest.previous() = skips.skip(PREVIOUS)

    private fun PlayerUnderTest.pause() {
        engine.isPlaying = false
    }

    @Nested
    inner class Playing {
        @Test
        fun `follows the new order without touching playback when another track is moved`() =
            runTest {
                // Arrange
                val moves = listOf(4 to 2, 2 to 4, 3 to 0, 0 to 2)
                val sessions = moves.map { session(index = 1, positionMs = 60_000) }
                val runs = sessions.map { it.player.skips.playthroughId }

                // Act
                sessions.zip(moves) { session, (from, to) -> session.move(from, to) }

                // Assert
                assertThat(sessions.map { it.order() })
                    .containsExactly(
                        listOf(1L, 2L, 5L, 3L, 4L),
                        listOf(1L, 2L, 4L, 5L, 3L),
                        listOf(4L, 1L, 2L, 3L, 5L),
                        listOf(2L, 3L, 1L, 4L, 5L),
                    ).inOrder()
                assertThat(sessions.map { it.current() to it.status }.distinct()).containsExactly(2L to "playing")
                assertThat(sessions.map { it.player.engine.currentPositionMs }.distinct()).containsExactly(60_000L)
                assertThat(sessions.map { it.player.skips.playthroughId }).isEqualTo(runs)
                assertThat(sessions.flatMap { it.player.engine.started + it.player.engine.cued }).isEmpty()
            }

        @Test
        fun `plays what follows in the new order when a track was moved`() =
            runTest {
                // Arrange
                val moves = listOf(4 to 2, 2 to 4, 3 to 0, 0 to 2, 1 to 0, 1 to 3)
                val sessions = moves.map { (from, to) -> session(index = 1).also { it.move(from, to) } }

                // Act
                val following = sessions.map { trackAfter(it) { finishTrack() } }

                // Assert
                assertThat(following).containsExactly(5L, 4L, 3L, 3L, 1L, 5L).inOrder()
            }

        @Test
        fun `keeps the current track in its new place when it is moved`() =
            runTest {
                // Arrange
                val sessions = listOf(0, 3).map { it to session(index = 1, positionMs = 60_000) }

                // Act
                sessions.forEach { (to, session) -> session.move(1, to) }

                // Assert
                assertThat(sessions.map { (_, it) -> it.order() })
                    .containsExactly(listOf(2L, 1L, 3L, 4L, 5L), listOf(1L, 3L, 4L, 2L, 5L))
                    .inOrder()
                assertThat(sessions.map { (_, it) -> it.current() to it.status }.distinct())
                    .containsExactly(2L to "playing")
                assertThat(sessions.map { (_, it) -> it.player.engine.currentPositionMs }.distinct())
                    .containsExactly(60_000L)
            }

        @Test
        fun `obeys the repeat mode when the current track is moved to the end`() =
            runTest {
                // Arrange
                val sessions = RepeatMode.entries.associateWith { session(index = 1).apply { player.repeating(it) } }
                sessions.values.forEach { it.move(1, 4) }

                // Act
                val following = sessions.mapValues { (_, session) -> trackAfter(session) { finishTrack() } }

                // Assert
                assertThat(following)
                    .containsExactly(RepeatMode.OFF, null, RepeatMode.ALL, 1L, RepeatMode.ONE, 2L)
                assertThat(sessions.getValue(RepeatMode.OFF).status).isEqualTo("ended")
            }

        @Test
        fun `keeps the session paused or stopped when a track is moved`() =
            runTest {
                // Arrange
                val moves = listOf(4 to 2, 1 to 3)
                val paused = moves.map { session(index = 1, positionMs = 60_000).also { it.player.pause() } }
                val stopped = moves.map { session(index = 1, positionMs = 60_000).also { it.player.stops.stop() } }

                // Act
                (paused + stopped).zip(moves + moves) { session, (from, to) -> session.move(from, to) }
                val summaries = (paused + stopped).map { it.current() to it.status }
                val resumed = stopped.map { trackAfter(it) { stops.resume() } to it.player.engine.currentPositionMs }
                val following = stopped.map { trackAfter(it) { finishTrack() } }

                // Assert
                assertThat(summaries)
                    .containsExactly(2L to "paused", 2L to "paused", 2L to "stopped", 2L to "stopped")
                    .inOrder()
                assertThat(resumed.distinct()).containsExactly(2L to 60_000L)
                assertThat(following.distinct()).containsExactly(5L)
            }

        @Test
        fun `passes over the current track in the new order when it fails after moving`() =
            runTest {
                // Arrange
                val sessions = listOf(4 to 2, 1 to 3).map { it to session(index = 1) }
                sessions.forEach { (move, session) -> session.move(move.first, move.second) }

                // Act
                val following = sessions.map { (_, session) -> trackAfter(session) { failTrack() } }

                // Assert
                assertThat(following.distinct()).containsExactly(5L)
            }

        @Test
        fun `keeps preparing the same track when it is moved before it can sound`() =
            runTest {
                // Arrange
                val sessions = listOf(1 to 3, 4 to 2).map { it to session(index = 0) }
                sessions.forEach { (_, session) -> session.player.next() }

                // Act
                sessions.forEach { (move, session) -> session.move(move.first, move.second) }
                advanceUntilIdle()

                // Assert
                assertThat(sessions.map { (_, session) -> session.current() to session.status })
                    .containsExactly(3L to "playing", 2L to "playing")
                    .inOrder()
            }

        @Test
        fun `skips over the new order when both neighbours were moved`() =
            runTest {
                // Arrange
                val sessions = List(2) { session(index = 1, positionMs = 2_000).also { it.player.pause() } }
                sessions.forEach {
                    it.move(2, 1)
                    it.move(4, 3)
                }

                // Act
                val next = trackAfter(sessions[0]) { next() }
                val previous = trackAfter(sessions[1]) { previous() }

                // Assert
                assertThat(listOf(next, previous)).containsExactly(5L, 3L).inOrder()
            }

        @Test
        fun `passes over an unplayable track when it is moved after the current one`() =
            runTest {
                // Arrange
                val session = session(index = 1, unsupported = setOf(3), damaged = setOf(3))
                session.move(3, 2)

                // Act
                val following = trackAfter(session) { finishTrack() }

                // Assert
                assertThat(session.order()).containsExactly(1L, 2L, 4L, 3L, 5L).inOrder()
                assertThat(following).isEqualTo(3L)
            }

        @Test
        fun `keeps a paused track held at its end when it is moved`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.pause()
                session.player.seeks.seek(session.player.engine.durationMs)

                // Act
                session.move(1, 3)
                val isHeld = session.player.seeks.isHeldAtEnd
                val following = trackAfter(session) { resume() }

                // Assert
                assertThat(isHeld).isTrue()
                assertThat(following).isEqualTo(5L)
            }

        @Test
        fun `leaves the other copy in its place when one is moved`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.enqueues.enqueue(PlayerCommand.Enqueue(4, PLAY_NEXT))
                val other = session(index = 3)
                other.player.enqueues.enqueue(PlayerCommand.Enqueue(4, PLAY_NEXT))
                val currentId = other.player.loadedQueue.entries.orEmpty()[3].queueItemId

                // Act
                session.move(2, 0)
                other.move(4, 0)

                // Assert
                assertThat(session.order()).containsExactly(4L, 1L, 2L, 3L, 4L, 5L).inOrder()
                assertThat(
                    other.player.loadedQueue.entries.orEmpty()[other.player.skips.displayedPoint.index].queueItemId,
                )
                    .isEqualTo(currentId)
            }
    }

    @Nested
    inner class Shuffle {
        @Test
        fun `keeps the order made by hand when shuffle is turned on and off`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.move(4, 2)

                // Act
                session.player.shuffleInto(QueueOrder(listOf(1, 4, 0, 3, 2)))
                session.player.shuffles.changeTo(isEnabled = false)

                // Assert
                assertThat(session.order()).containsExactly(1L, 2L, 5L, 3L, 4L).inOrder()
                assertThat(session.current()).isEqualTo(2L)
            }

        @Test
        fun `changes only the shuffled order when a track is moved with shuffle on`() =
            runTest {
                // Arrange
                val session = session(index = 4).apply { player.shuffled(ORDER_R) }

                // Act
                session.move(4, 2)
                val shuffled = session.order()
                session.player.shuffles.changeTo(isEnabled = false)

                // Assert
                assertThat(shuffled).containsExactly(3L, 5L, 2L, 1L, 4L).inOrder()
                assertThat(session.order()).containsExactly(1L, 2L, 3L, 4L, 5L).inOrder()
                assertThat(session.current()).isEqualTo(5L)
            }

        @Test
        fun `saves both orders when a track is moved`() =
            runTest {
                // Arrange
                val sequential = session(index = 1)
                val shuffled = session(index = 4).apply { player.shuffled(ORDER_R) }

                // Act
                sequential.move(4, 2)
                shuffled.move(4, 2)

                // Assert
                val byHand = listOf(1L, 2L, 5L, 3L, 4L)
                assertThat(sequential.saved(sequential.player.repository.playbackOrder)).isEqualTo(byHand)
                assertThat(sequential.saved(sequential.player.repository.originalOrder)).isEqualTo(byHand)
                assertThat(shuffled.saved(shuffled.player.repository.playbackOrder))
                    .containsExactly(3L, 5L, 2L, 1L, 4L)
                    .inOrder()
                assertThat(shuffled.saved(shuffled.player.repository.originalOrder))
                    .containsExactly(1L, 2L, 3L, 4L, 5L)
                    .inOrder()
                assertThat(sequential.player.repository.currentQueueItemId)
                    .isEqualTo(FakeActivePlaybackDao.queueItemId(1))
            }
    }

    @Nested
    inner class Ended {
        @Test
        fun `continues after the last track in any repeat mode when something is left after it`() =
            runTest {
                // Arrange
                val moves = RepeatMode.entries.flatMap { mode -> listOf(Triple(mode, 1, 4), Triple(mode, 4, 0)) }
                val sessions = moves.map { (mode, from, to) -> endedSession(mode).also { it.move(from, to) } }
                val summaries = sessions.map { Triple(it.current(), it.status, it.canContinue()) }

                // Act
                val following = sessions.map { trackAfter(it) { next() } }

                // Assert
                assertThat(summaries.distinct()).containsExactly(Triple(5L, "ended", true))
                assertThat(following).containsExactly(2L, 1L, 2L, 1L, 2L, 1L).inOrder()
            }

        @Test
        fun `depends on the repeat mode when nothing is left after the last track`() =
            runTest {
                // Arrange
                val sessions = RepeatMode.entries.associateWith { endedSession(it).apply { move(1, 0) } }
                val offered = sessions.values.map { it.canContinue() }

                // Act
                val following = sessions.mapValues { (_, session) -> trackAfter(session) { next() } }

                // Assert
                assertThat(offered.distinct()).containsExactly(false)
                assertThat(following)
                    .containsExactly(RepeatMode.OFF, null, RepeatMode.ALL, 2L, RepeatMode.ONE, null)
            }

        @Test
        fun `no longer continues when the track added after the end is moved to the beginning`() =
            runTest {
                // Arrange
                val sessions =
                    RepeatMode.entries.associateWith { mode ->
                        endedSession(mode).apply {
                            player.enqueues.enqueue(PlayerCommand.Enqueue(X, APPEND))
                            move(5, 0)
                        }
                    }
                val offered = sessions.values.map { it.canContinue() }

                // Act
                val following = sessions.mapValues { (_, session) -> trackAfter(session) { next() } }

                // Assert
                assertThat(offered.distinct()).containsExactly(false)
                assertThat(following)
                    .containsExactly(RepeatMode.OFF, null, RepeatMode.ALL, X, RepeatMode.ONE, null)
            }

        @Test
        fun `goes back to the last track and then follows the new order when a track was moved`() =
            runTest {
                // Arrange
                val session = endedSession().apply { move(1, 4) }

                // Act
                val restarted = trackAfter(session) { previous() }
                val following = trackAfter(session) { finishTrack() }

                // Assert
                assertThat(listOf(restarted, following)).containsExactly(5L, 2L).inOrder()
            }

        @Test
        fun `continues with the tracks that were already after the last one when any is moved`() =
            runTest {
                // Arrange
                val session = session(index = 1).apply { player.shuffled(ORDER_R) }
                session.player.finishTrack()
                advanceUntilIdle()
                session.player.shuffles.changeTo(isEnabled = false)
                val before = session.canContinue()

                // Act
                session.move(4, 0)
                val after = session.canContinue()
                val following = trackAfter(session) { next() }

                // Assert
                assertThat(listOf(before, after)).containsExactly(false, true).inOrder()
                assertThat(following).isEqualTo(3L)
            }

        @Test
        fun `does not offer to continue when the moved track is unplayable`() =
            runTest {
                // Arrange
                val session = endedSession(unsupported = setOf(1))

                // Act
                session.move(1, 4)

                // Assert
                assertThat(session.canContinue()).isFalse()
            }

        @Test
        fun `changes nothing when the track is left where it was`() =
            runTest {
                // Arrange
                val session = session(index = 1).apply { player.shuffled(ORDER_R) }
                session.player.finishTrack()
                advanceUntilIdle()
                session.player.shuffles.changeTo(isEnabled = false)
                val writes = session.player.repository.writeCount

                // Act
                val result = session.move(2, 2)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(session.canContinue()).isFalse()
                assertThat(session.player.repository.writeCount).isEqualTo(writes)
            }
    }

    @Nested
    inner class Pending {
        @Test
        fun `counts the taps over the new order when a track is moved before they settle`() =
            runTest {
                // Arrange
                val session = session(index = 0)
                session.player.next()
                session.player.next()

                // Act
                session.move(4, 1)
                advanceUntilIdle()

                // Assert
                assertThat(session.order()).containsExactly(1L, 5L, 2L, 3L, 4L).inOrder()
                assertThat(session.current()).isEqualTo(2L)
            }

        @Test
        fun `counts the taps over the new order when a track is moved after the check`() =
            runTest {
                // Arrange
                val session = session(index = 0)
                session.player.next()
                advanceTimeBy(PlayerUnderTest.CHECK_MS * 2)

                // Act
                session.move(4, 1)
                advanceUntilIdle()

                // Assert
                assertThat(session.current()).isEqualTo(5L)
                assertThat(session.player.repository.currentQueueItemId)
                    .isEqualTo(FakeActivePlaybackDao.queueItemId(4))
            }

        @Test
        fun `does not try a failed track again when it is moved after the one being prepared`() =
            runTest {
                // Arrange
                val session = session(index = 0, damaged = setOf(1, 2)).apply { player.repeating(RepeatMode.ALL) }
                session.player.finishTrack()

                // Act
                session.move(1, 2)
                advanceUntilIdle()

                // Assert
                assertThat(session.order()).containsExactly(1L, 3L, 2L, 4L, 5L).inOrder()
                assertThat(session.current()).isEqualTo(4L)
                assertThat(session.player.engine.cued).containsExactly(2, 3).inOrder()
            }
    }

    @Nested
    inner class Purged {
        /** P2 left the library while it was the current track of P1, P2, P3, P4. */
        private fun TestScope.purgedSession(): Session = session(index = 1, size = 4).apply { queue.purged = setOf(1) }

        @Test
        fun `keeps the place of the hidden current track when others are moved`() =
            runTest {
                // Arrange
                val before = purgedSession()
                val inPlace = purgedSession()

                // Act
                before.move(2, 0)
                inPlace.move(2, 1)
                val current = listOf(before, inPlace).map { it.current() }
                val following = listOf(before, inPlace).map { trackAfter(it) { finishTrack() } }

                // Assert
                assertThat(before.order()).containsExactly(4L, 1L, 3L).inOrder()
                assertThat(inPlace.order()).containsExactly(1L, 4L, 3L).inOrder()
                assertThat(current.distinct()).containsExactly(null)
                assertThat(following).containsExactly(3L, 4L).inOrder()
            }

        @Test
        fun `keeps the session paused or stopped when others are moved`() =
            runTest {
                // Arrange
                val paused = purgedSession().also { it.player.pause() }
                val stopped = purgedSession().also { it.player.stops.stop() }

                // Act
                paused.move(2, 1)
                stopped.move(2, 1)
                val statuses = listOf(paused.status, stopped.status)
                paused.player.resume()
                val afterPause = trackAfter(paused) { finishTrack() }
                val afterStop = trackAfter(stopped) { stops.resume() }

                // Assert
                assertThat(statuses).containsExactly("paused", "stopped").inOrder()
                assertThat(listOf(afterPause, afterStop)).containsExactly(4L, 4L)
            }

        @Test
        fun `continues with the track left after the hidden one when the queue had ended`() =
            runTest {
                // Arrange
                val session = session(index = 3, size = 4)
                session.player.finishTrack()
                advanceUntilIdle()
                session.queue.purged = setOf(3)

                // Act
                session.move(0, 2)
                val canContinue = session.canContinue()
                val following = trackAfter(session) { next() }

                // Assert
                assertThat(session.order()).containsExactly(2L, 3L, 1L).inOrder()
                assertThat(canContinue).isTrue()
                assertThat(following).isEqualTo(1L)
            }
    }

    @Nested
    inner class ListeningPoint {
        private fun TestScope.podcastSession(index: Int): Session {
            val queue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))
            return Session(queue, playerUnderTest(queue, index, markers = mapOf(Z to SAVED_MS)))
        }

        @Test
        fun `keeps the listening point of a podcast when it is moved`() =
            runTest {
                // Arrange
                val session = podcastSession(index = 0)

                // Act
                session.move(1, 2)
                val marker = session.player.repository.markers[Z]
                val following = List(2) { trackAfter(session) { next() } }

                // Assert
                assertThat(marker).isEqualTo(SAVED_MS)
                assertThat(following).containsExactly(3L, Z).inOrder()
                assertThat(session.player.engine.currentPositionMs).isEqualTo(SAVED_MS)
            }

        @Test
        fun `keeps protecting the listening point of a restarted podcast when another track is moved`() =
            runTest {
                // Arrange
                val session = podcastSession(index = 1)
                session.player.engine.currentPositionMs = SAVED_MS
                session.player.previous()
                advanceUntilIdle()
                session.player.engine.currentPositionMs = 2_000

                // Act
                session.move(0, 2)
                val following = trackAfter(session) { next() }

                // Assert
                assertThat(following).isEqualTo(3L)
                assertThat(session.player.repository.markers[Z]).isEqualTo(SAVED_MS)
            }
    }

    @Nested
    inner class Rejecting {
        @Test
        fun `changes nothing when the queue is not the one that was reordered`() =
            runTest {
                // Arrange
                val purged = session(index = 1).apply { queue.purged = setOf(4) }
                val reshuffled = session(index = 1).apply { player.shuffled(ORDER_R) }
                val command = PlayerCommand.ReorderQueue(listOf(103, 100, 101, 102, 104), movedQueueItemId = 103)

                // Act
                val results = listOf(purged, reshuffled).map { it.player.reorders.reorder(command) }

                // Assert
                assertThat(results.distinct()).containsExactly(OperationResult.Failure(DomainError.ReorderMismatch))
                assertThat(purged.order()).containsExactly(1L, 2L, 3L, 4L).inOrder()
                assertThat(reshuffled.order()).containsExactly(3L, 5L, 1L, 4L, 2L).inOrder()
                assertThat(listOf(purged, reshuffled).map { it.player.engine.moveCount }.distinct()).containsExactly(0)
            }

        @Test
        fun `fails when there is no session`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                val command = PlayerCommand.ReorderQueue(listOf(104, 100, 101, 102, 103), movedQueueItemId = 104)
                session.player.engine.clear()

                // Act
                val result = session.player.reorders.reorder(command)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Failure(DomainError.NoActiveSession))
            }
    }

    private companion object {
        const val X = FakeActivePlaybackDao.FIRST_LIBRARY_TRACK

        /** The podcast, second of its queue. */
        const val Z = 2L
        const val SAVED_MS = 2_400_000L

        /** P3, P5, P1, P4, P2. */
        val ORDER_R = QueueOrder(listOf(2, 4, 0, 3, 1))
    }
}
