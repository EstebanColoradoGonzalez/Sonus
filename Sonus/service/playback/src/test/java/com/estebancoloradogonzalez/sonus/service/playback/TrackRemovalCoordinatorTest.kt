package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode.APPEND
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode.PLAY_NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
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
 * Removing tracks over the real coordinators (US-021). Tracks are named by their id: P1 to P5 are 1 to 5, and X comes
 * from the library. The engine rejects losing its current track, so it never chooses another by itself.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackRemovalCoordinatorTest {
    /** One player over its own queue: unlike adding, removing changes what the others would read. */
    private class Session(
        val queue: FakeActivePlaybackDao,
        val player: PlayerUnderTest,
    ) {
        val closure = player.skips.closure

        val sounds: Boolean
            get() = player.engine.isPlaying && !player.engine.isSilent && closure.isOpen && !player.skips.isNavigating

        val status: String
            get() =
                when {
                    player.engine.itemCount == 0 -> "closed"
                    closure.isQueueEnded -> "ended"
                    closure.stoppedAt != null -> "stopped"
                    sounds -> "playing"
                    else -> "paused"
                }

        suspend fun trackOf(queueItemId: Long?): Long? =
            queue.activeQueue().firstOrNull { it.queueItemId == queueItemId }?.trackId

        /** Removes the place of the first copy of [trackId]. */
        suspend fun remove(trackId: Long): OperationResult<Unit> {
            val item = queue.activeQueue().first { it.trackId == trackId }
            return player.removals.remove(PlayerCommand.RemoveFromQueue(item.queueItemId))
        }

        suspend fun enqueue(trackId: Long) = player.enqueues.enqueue(PlayerCommand.Enqueue(trackId, APPEND))

        /** Tracks of the engine in the order they play. */
        suspend fun order(): List<Long?> =
            player.loadedQueue.entriesIn(player.engine.order).map { trackOf(it.queueItemId) }

        /** The track the surfaces show. */
        suspend fun current(): Long? =
            trackOf(player.loadedQueue.entries.orEmpty().getOrNull(player.skips.displayedPoint.index)?.queueItemId)

        suspend fun savedCurrent(): Long? = trackOf(player.repository.currentQueueItemId)

        suspend fun summary(): Pair<Long?, String> = current() to status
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
        // Building the queue saved where it starts.
        player.repository.currentQueueItemId = FakeActivePlaybackDao.queueItemId(index)
        return Session(queue, player)
    }

    private fun TestScope.endedSession(mode: RepeatMode = RepeatMode.OFF): Session {
        val session = session(index = 4)
        session.player.finishTrack()
        advanceUntilIdle()
        session.player.repeating(mode)
        return session
    }

    private suspend fun TestScope.removeAndSettle(
        session: Session,
        trackId: Long,
    ): Pair<Long?, String> {
        session.remove(trackId)
        advanceUntilIdle()
        return session.summary()
    }

    private suspend fun TestScope.trackAfter(
        session: Session,
        action: PlayerUnderTest.() -> Unit,
    ): Long? {
        session.player.action()
        advanceUntilIdle()
        return session.current().takeIf { session.sounds }
    }

    private fun PlayerUnderTest.next() = skips.skip(NEXT)

    private fun PlayerUnderTest.previous() = skips.skip(PREVIOUS)

    private fun PlayerUnderTest.pause() {
        engine.isPlaying = false
    }

    @Nested
    inner class Others {
        @Test
        fun `leaves playback alone when another track is removed`() =
            runTest {
                // Arrange
                val removed = listOf(1L, 3L, 5L)
                val playing = removed.map { session(index = 1, positionMs = 60_000) }
                val paused = removed.map { session(index = 1, positionMs = 60_000).also { it.player.pause() } }
                val runs = (playing + paused).map { it.player.skips.playthroughId }

                // Act
                (playing + paused).zip(removed + removed) { session, track -> session.remove(track) }
                advanceUntilIdle()

                // Assert
                val sessions = playing + paused
                assertThat(playing.map { it.summary() }.distinct()).containsExactly(2L to "playing")
                assertThat(paused.map { it.summary() }.distinct()).containsExactly(2L to "paused")
                assertThat(sessions.map { it.player.engine.currentPositionMs }.distinct()).containsExactly(60_000L)
                assertThat(sessions.map { it.player.skips.playthroughId }).isEqualTo(runs)
                assertThat(sessions.flatMap { it.player.engine.started + it.player.engine.cued }).isEmpty()
                assertThat(sessions.map { it.savedCurrent() }.distinct()).containsExactly(2L)
            }

        @Test
        fun `follows the reduced queue when another track was removed`() =
            runTest {
                // Arrange
                val sessions = listOf(1L, 3L, 5L).map { track -> session(index = 1).also { it.remove(track) } }

                // Act
                val ending = sessions.map { session -> trackAfter(session) { finishTrack() } }

                // Assert
                assertThat(ending).containsExactly(3L, 4L, 3L).inOrder()
            }

        @Test
        fun `stays stopped at the same point when another track is removed`() =
            runTest {
                // Arrange
                val sessions = listOf(1L, 3L, 5L).map { it to session(index = 1, positionMs = 60_000) }
                sessions.forEach { (_, session) -> session.player.stops.stop() }

                // Act
                sessions.forEach { (track, session) -> session.remove(track) }
                advanceUntilIdle()
                val stopped = sessions.map { (_, session) -> session.summary() }
                val resumed = sessions.map { (_, session) -> trackAfter(session) { stops.resume() } }

                // Assert
                assertThat(stopped.distinct()).containsExactly(2L to "stopped")
                assertThat(resumed.distinct()).containsExactly(2L)
                assertThat(sessions.map { (_, session) -> session.player.engine.currentPositionMs }.distinct())
                    .containsExactly(60_000L)
            }

        @Test
        fun `leaves the other copy in its place when one is removed`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.enqueues.enqueue(PlayerCommand.Enqueue(4, PLAY_NEXT))
                val copy = session.player.loadedQueue.entries.orEmpty()[2].queueItemId

                // Act
                session.player.removals.remove(PlayerCommand.RemoveFromQueue(checkNotNull(copy)))

                // Assert
                assertThat(session.order()).containsExactly(1L, 2L, 3L, 4L, 5L).inOrder()
                assertThat(session.current()).isEqualTo(2L)
            }

        @Test
        fun `keeps a paused track held at its end when an earlier one is removed`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.pause()
                session.player.seeks.seek(session.player.engine.durationMs)

                // Act
                session.remove(1)
                val isHeld = session.player.seeks.isHeldAtEnd
                val following = trackAfter(session) { resume() }

                // Assert
                assertThat(isHeld).isTrue()
                assertThat(following).isEqualTo(3L)
            }

        @Test
        fun `leaves the track being prepared after a failure when another one is removed`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.failTrack()

                // Act
                val summary = removeAndSettle(session, 2)

                // Assert
                assertThat(summary).isEqualTo(3L to "playing")
                assertThat(session.savedCurrent()).isEqualTo(3L)
            }
    }

    @Nested
    inner class Current {
        @Test
        fun `goes to the next track keeping its state when the current one is removed`() =
            runTest {
                // Arrange
                val playing = session(index = 1, positionMs = 60_000)
                val paused = session(index = 1, positionMs = 60_000).also { it.player.pause() }
                val stopped = session(index = 1, positionMs = 60_000).also { it.player.stops.stop() }
                val sessions = listOf(playing, paused, stopped)

                // Act
                val summaries = sessions.map { removeAndSettle(it, 2) }

                // Assert
                assertThat(summaries).containsExactly(3L to "playing", 3L to "paused", 3L to "stopped").inOrder()
                assertThat(sessions.map { it.order() }.distinct()).containsExactly(listOf(1L, 3L, 4L, 5L))
                assertThat(sessions.map { it.player.skips.displayedPoint.positionMs }.distinct()).containsExactly(0L)
                assertThat(sessions.map { it.savedCurrent() }.distinct()).containsExactly(3L)
                assertThat(sessions.map { it.player.repository.positionMs }.distinct()).containsExactly(0L)
            }

        @Test
        fun `plays the new track when resumed after removing the current one`() =
            runTest {
                // Arrange
                val paused = session(index = 1).also { it.player.pause() }
                val stopped = session(index = 1).also { it.player.stops.stop() }
                listOf(paused, stopped).forEach { removeAndSettle(it, 2) }

                // Act
                val tracks =
                    listOf(trackAfter(paused) { resume() }, trackAfter(stopped) { stops.resume() })

                // Assert
                assertThat(tracks).containsExactly(3L, 3L)
            }

        @Test
        fun `sounds within a second when the current track is removed while playing`() =
            runTest {
                // Arrange
                val session = session(index = 1)

                // Act
                session.remove(2)
                advanceTimeBy(999)

                // Assert
                assertThat(session.summary()).isEqualTo(3L to "playing")
            }

        @Test
        fun `follows the repeat mode when the last track is removed`() =
            runTest {
                // Arrange
                val modes = listOf(RepeatMode.ALL, RepeatMode.OFF, RepeatMode.ONE)
                val states: List<PlayerUnderTest.() -> Unit> = listOf({}, { pause() }, { stops.stop() })
                val sessions =
                    modes.map { mode ->
                        states.map { enter ->
                            session(index = 4).also {
                                it.player.repeating(mode)
                                it.player.enter()
                            }
                        }
                    }

                // Act
                val summaries = sessions.map { byState -> byState.map { removeAndSettle(it, 5) } }

                // Assert
                val ended = List(3) { 4L to "ended" }
                assertThat(summaries)
                    .containsExactly(listOf(1L to "playing", 1L to "paused", 1L to "stopped"), ended, ended)
                    .inOrder()
                assertThat(sessions.drop(1).flatten().map { it.player.repository.resumeStatus }.distinct())
                    .containsExactly(ResumeStatus.STOPPED)
                assertThat(sessions.map { byState -> byState.map { it.savedCurrent() }.distinct().single() })
                    .containsExactly(1L, 4L, 4L)
                    .inOrder()
            }

        @Test
        fun `plays the last track that remains when previous is requested after the queue ended`() =
            runTest {
                // Arrange
                val session = session(index = 4)
                removeAndSettle(session, 5)

                // Act
                val track = trackAfter(session) { previous() }

                // Assert
                assertThat(track).isEqualTo(4L)
                assertThat(session.player.engine.currentPositionMs).isEqualTo(0L)
            }

        @Test
        fun `repeats the new track when one track repeats`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.repeating(RepeatMode.ONE)
                removeAndSettle(session, 2)

                // Act
                val track = trackAfter(session) { finishTrack() }

                // Assert
                assertThat(track).isEqualTo(3L)
                assertThat(session.player.engine.repeatMode).isEqualTo(RepeatMode.ONE)
            }

        @Test
        fun `passes over the unplayable tracks when the current one is removed`() =
            runTest {
                // Arrange
                val build =
                    listOf<() -> Session>(
                        { session(index = 1, unsupported = setOf(2)) },
                        { session(index = 1, damaged = setOf(2)) },
                    )
                val playing = build.map { it() }
                val paused = build.map { create -> create().also { it.player.pause() } }
                val stopped = build.map { create -> create().also { it.player.stops.stop() } }

                // Act
                val summaries = (playing + paused + stopped).map { removeAndSettle(it, 2) }
                val resumed = trackAfter(stopped.last()) { stops.resume() }

                // Assert
                assertThat(summaries)
                    .containsExactly(
                        4L to "playing",
                        4L to "playing",
                        4L to "paused",
                        4L to "paused",
                        4L to "stopped",
                        3L to "stopped",
                    ).inOrder()
                assertThat(resumed).isEqualTo(4L)
            }

        @Test
        fun `ends at the closest track that remains when none can be played`() =
            runTest {
                // Arrange
                val sessions =
                    RepeatMode.entries.flatMap { mode ->
                        listOf(
                            session(index = 1, size = 3, unsupported = setOf(0, 2)),
                            session(index = 1, size = 3, damaged = setOf(0, 2)),
                        ).onEach { it.player.repeating(mode) }
                    }

                // Act
                val summaries = sessions.map { removeAndSettle(it, 2) }

                // Assert
                assertThat(summaries.distinct()).containsExactly(1L to "ended")
                assertThat(sessions.map { it.order() }.distinct()).containsExactly(listOf(1L, 3L))
            }
    }

    @Nested
    inner class Shuffled {
        @Test
        fun `takes the track out of both orders when shuffle is on`() =
            runTest {
                // Arrange
                val sessions = listOf(1L, 5L).map { it to session(index = 4) }
                sessions.forEach { (_, session) -> session.player.shuffled(ORDER_R) }

                // Act
                val summaries = sessions.map { (track, session) -> removeAndSettle(session, track) }
                val shuffled = sessions.map { (_, session) -> session.order() }
                sessions.forEach { (_, session) -> session.player.shuffles.changeTo(isEnabled = false) }
                val original = sessions.map { (_, session) -> session.order() }

                // Assert
                assertThat(summaries).containsExactly(5L to "playing", 1L to "playing").inOrder()
                assertThat(shuffled).containsExactly(listOf(3L, 5L, 4L, 2L), listOf(3L, 1L, 4L, 2L)).inOrder()
                assertThat(original).containsExactly(listOf(2L, 3L, 4L, 5L), listOf(1L, 2L, 3L, 4L)).inOrder()
            }
    }

    @Nested
    inner class Ended {
        @Test
        fun `stays ended at the same track when another one is removed`() =
            runTest {
                // Arrange
                val session = endedSession()

                // Act
                val summary = removeAndSettle(session, 2)

                // Assert
                assertThat(summary).isEqualTo(5L to "ended")
                assertThat(session.savedCurrent()).isEqualTo(5L)
            }

        @Test
        fun `follows the repeat mode when the track it ended at is removed`() =
            runTest {
                // Arrange
                val sessions = listOf(RepeatMode.OFF, RepeatMode.ONE, RepeatMode.ALL).map { endedSession(it) }

                // Act
                val summaries = sessions.map { removeAndSettle(it, 5) }

                // Assert
                assertThat(summaries).containsExactly(4L to "ended", 4L to "ended", 1L to "stopped").inOrder()
            }

        @Test
        fun `cannot go on when the track added after the end is removed`() =
            runTest {
                // Arrange
                val plain = endedSession()
                val shuffled = endedSession().also { it.player.shuffleInto(ORDER_S) }
                val sessions = listOf(plain, shuffled)
                sessions.forEach { it.enqueue(X) }

                // Act
                val summaries = sessions.map { removeAndSettle(it, X) }
                val following = sessions.map { it.player.skips.followingAfterEnd }
                val next = sessions.map { session -> trackAfter(session) { next() } }

                // Assert
                assertThat(summaries.distinct()).containsExactly(5L to "ended")
                assertThat(following.distinct()).containsExactly(emptyList<Int>())
                assertThat(next.distinct()).containsExactly(null)
            }

        @Test
        fun `can still go on when only one of the added tracks is removed`() =
            runTest {
                // Arrange
                val session = endedSession()
                listOf(X, 4L).forEach { session.enqueue(it) }
                removeAndSettle(session, X)

                // Act
                val track = trackAfter(session) { next() }

                // Assert
                assertThat(track).isEqualTo(4L)
            }

        @Test
        fun `stops at the track that follows when the one it ended at is removed`() =
            runTest {
                // Arrange
                val enlarged = endedSession().also { it.enqueue(X) }
                val shuffled = endedSession().also { it.player.shuffleInto(ORDER_S) }
                val sessions = listOf(enlarged, shuffled)

                // Act
                val summaries = sessions.map { removeAndSettle(it, 5) }
                val resumed = sessions.map { session -> trackAfter(session) { stops.resume() } }

                // Assert
                assertThat(summaries).containsExactly(X to "stopped", 2L to "stopped").inOrder()
                assertThat(resumed).containsExactly(X, 2L).inOrder()
            }
    }

    @Nested
    inner class Emptied {
        @Test
        fun `closes the session when the only track is removed`() =
            runTest {
                // Arrange
                val states: List<PlayerUnderTest.() -> Unit> =
                    listOf({}, { pause() }, { stops.stop() }, { skips.onTrackCompleted(0) })
                val sessions =
                    RepeatMode.entries.flatMap { mode ->
                        states.map { enter ->
                            session(index = 0, size = 1).also {
                                it.player.enter()
                                it.player.repeating(mode)
                            }
                        }
                    }

                // Act
                sessions.forEach { it.remove(1) }
                advanceUntilIdle()

                // Assert
                assertThat(sessions.map { it.status }.distinct()).containsExactly("closed")
                assertThat(sessions.map { it.player.engine.isPlaying }.distinct()).containsExactly(false)
                assertThat(sessions.map { it.player.repository.currentQueueItemId }.distinct()).containsExactly(null)
                assertThat(sessions.map { it.player.engine.repeatMode }.distinct())
                    .containsExactlyElementsIn(RepeatMode.entries)
            }

        @Test
        fun `rejects adding a track when the session was closed`() =
            runTest {
                // Arrange
                val session = session(index = 0, size = 1)
                session.remove(1)

                // Act
                val result = session.enqueue(X)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Failure(DomainError.NoActiveSession))
            }
    }

    @Nested
    inner class Purged {
        /** P2 is current but it left the library, and every other track is removed. */
        private suspend fun TestScope.emptiedSession(enter: PlayerUnderTest.() -> Unit = {}): Session {
            val session = session(index = 1, positionMs = 60_000)
            session.player.enter()
            session.queue.purged = setOf(1)
            listOf(1L, 3L, 4L, 5L).forEach { session.remove(it) }
            advanceUntilIdle()
            return session
        }

        @Test
        fun `goes on with the current track when all the others are removed`() =
            runTest {
                // Arrange
                val states: List<PlayerUnderTest.() -> Unit> = listOf({}, { pause() }, { stops.stop() })

                // Act
                val sessions = states.map { emptiedSession(it) }

                // Assert
                assertThat(sessions.map { it.status }).containsExactly("playing", "paused", "closed").inOrder()
                assertThat(sessions.take(2).map { it.player.engine.currentPositionMs }.distinct())
                    .containsExactly(60_000L)
            }

        @Test
        fun `closes the session when the current track is left in any repeat mode`() =
            runTest {
                // Arrange
                val exits: List<PlayerUnderTest.() -> Unit> =
                    listOf({ finishTrack() }, { next() }, { previous() }, { stops.stop() })
                val cases = RepeatMode.entries.flatMap { mode -> exits.map { mode to it } }
                val sessions = cases.map { (mode, _) -> emptiedSession { repeating(mode) } }

                // Act
                sessions.zip(cases) { session, (_, exit) -> session.player.exit() }
                advanceUntilIdle()

                // Assert
                assertThat(sessions.map { it.status }.distinct()).containsExactly("closed")
            }

        @Test
        fun `goes on with an added track when the queue was emptied`() =
            runTest {
                // Arrange
                val session = emptiedSession()
                session.enqueue(X)

                // Act
                val track = trackAfter(session) { finishTrack() }

                // Assert
                assertThat(track).isEqualTo(X)
            }
    }

    @Nested
    inner class Podcasts {
        private fun TestScope.podcastSession(
            index: Int,
            positionMs: Long = 0,
        ): Session {
            val queue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))
            return Session(queue, playerUnderTest(queue, index, positionMs, markers = mapOf(Z to SAVED_MS)))
        }

        @Test
        fun `saves the listening point only when the podcast is left while it is open`() =
            runTest {
                // Arrange
                val playing = podcastSession(index = 1, positionMs = 3_000_000)
                val waiting = podcastSession(index = 0)
                val ended = podcastSession(index = 1, positionMs = 3_000_000)
                removeAndSettle(ended, 3)
                ended.player.finishTrack()
                advanceUntilIdle()
                val sessions = listOf(playing, waiting, ended)

                // Act
                sessions.forEach { removeAndSettle(it, Z) }

                // Assert
                assertThat(sessions.map { it.player.repository.markers[Z] })
                    .containsExactly(3_000_000L, SAVED_MS, SAVED_MS)
                    .inOrder()
            }

        @Test
        fun `starts the podcast at its listening point when it takes over`() =
            runTest {
                // Arrange
                val playing = podcastSession(index = 0)
                val stopped = podcastSession(index = 0).also { it.player.stops.stop() }

                // Act
                val summaries = listOf(playing, stopped).map { removeAndSettle(it, 1) }

                // Assert
                assertThat(summaries).containsExactly(Z to "playing", Z to "stopped").inOrder()
                assertThat(listOf(playing, stopped).map { it.player.skips.displayedPoint.positionMs }.distinct())
                    .containsExactly(SAVED_MS)
                assertThat(listOf(playing, stopped).map { it.player.repository.positionMs }.distinct())
                    .containsExactly(SAVED_MS)
            }
    }

    @Nested
    inner class InProgress {
        @Test
        fun `counts or drops the pending taps when another track or the current one is removed`() =
            runTest {
                // Arrange
                val sessions = listOf(2L, 1L).map { it to session(index = 0) }
                sessions.forEach { (_, session) -> repeat(2) { session.player.next() } }
                advanceTimeBy(200)

                // Act
                sessions.forEach { (track, session) -> session.remove(track) }
                advanceUntilIdle()

                // Assert
                assertThat(sessions.map { (_, session) -> session.summary() })
                    .containsExactly(4L to "playing", 2L to "playing")
                    .inOrder()
            }

        @Test
        fun `stays paused when the current track is removed after pausing during a burst`() =
            runTest {
                // Arrange
                val session = session(index = 0)
                session.player.next()
                session.player.pause()
                session.player.skips.onPlayRequestChanged(isRequested = false)

                // Act
                val summary = removeAndSettle(session, 1)

                // Assert
                assertThat(summary).isEqualTo(2L to "paused")
            }

        @Test
        fun `goes on when the track being checked is removed`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.player.next()
                advanceTimeBy(PlayerUnderTest.CHECK_MS / 2)

                // Act
                val summary = removeAndSettle(session, 3)

                // Assert
                assertThat(summary).isEqualTo(4L to "playing")
            }

        @Test
        fun `leaves the new track too when it is removed before it sounds`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.remove(2)

                // Act
                val summary = removeAndSettle(session, 3)

                // Assert
                assertThat(summary).isEqualTo(4L to "playing")
                assertThat(session.player.engine.started.map { it.first }).containsExactly(1)
            }

        @Test
        fun `stops at the new track when it is requested before it sounds`() =
            runTest {
                // Arrange
                val session = session(index = 1, positionMs = 60_000)
                session.remove(2)

                // Act
                session.player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(session.summary()).isEqualTo(3L to "stopped")
                assertThat(session.savedCurrent()).isEqualTo(3L)
            }
    }

    @Nested
    inner class Rejecting {
        @Test
        fun `changes nothing when the same place is removed twice`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                val command = PlayerCommand.RemoveFromQueue(FakeActivePlaybackDao.queueItemId(2))
                session.player.removals.remove(command)

                // Act
                val result = session.player.removals.remove(command)

                // Assert
                assertThat(result)
                    .isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("queue_item", command.queueItemId)))
                assertThat(session.order()).containsExactly(1L, 2L, 4L, 5L).inOrder()
            }

        @Test
        fun `changes nothing when the place was purged from the library`() =
            runTest {
                // Arrange
                val session = session(index = 1)
                session.queue.purged = setOf(2)

                // Act
                val command = PlayerCommand.RemoveFromQueue(FakeActivePlaybackDao.queueItemId(2))
                val result = session.player.removals.remove(command)

                // Assert
                assertThat(result).isInstanceOf(OperationResult.Failure::class.java)
                assertThat(session.player.engine.itemCount).isEqualTo(5)
            }
    }

    private companion object {
        const val X = FakeActivePlaybackDao.FIRST_LIBRARY_TRACK

        /** The podcast, second of its queue. */
        const val Z = 2L
        const val SAVED_MS = 2_400_000L

        /** P3, P5, P1, P4, P2. */
        val ORDER_R = QueueOrder(listOf(2, 4, 0, 3, 1))

        /** P5, P2, P4, P1, P3. */
        val ORDER_S = QueueOrder(listOf(4, 1, 3, 0, 2))
    }
}
