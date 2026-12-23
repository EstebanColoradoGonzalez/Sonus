package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode.APPEND
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode.PLAY_NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Adding tracks over the real coordinators (US-020). Tracks are named by their id: P1 to P5 are 1 to 5, and X, A, B
 * and the podcast Z come from the library.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackEnqueueCoordinatorTest {
    private val queue = FakeActivePlaybackDao(List(5) { MUSIC }, library = listOf(MUSIC, MUSIC, MUSIC, PODCAST))

    private suspend fun PlayerUnderTest.enqueue(
        trackId: Long,
        mode: EnqueueMode,
    ) = enqueues.enqueue(PlayerCommand.Enqueue(trackId, mode))

    private suspend fun trackOf(queueItemId: Long?): Long? =
        queue.activeQueue().firstOrNull { it.queueItemId == queueItemId }?.trackId

    private suspend fun PlayerUnderTest.savedOrder(): List<Long?> =
        repository.playbackOrder.orEmpty().map { trackOf(it) }

    private suspend fun PlayerUnderTest.savedOriginalOrder(): List<Long?> =
        repository.originalOrder.orEmpty().map { trackOf(it) }

    /** Track the session is at, or `null` when nothing sounds. */
    private suspend fun PlayerUnderTest.soundingTrack(): Long? {
        val sounds = engine.isPlaying && !engine.isSilent && skips.closure.isOpen
        return if (sounds) trackOf(repository.currentQueueItemId) else null
    }

    private suspend fun TestScope.trackAfterNext(player: PlayerUnderTest): Long? {
        player.skips.skip(NEXT)
        advanceUntilIdle()
        return player.soundingTrack()
    }

    private suspend fun TestScope.trackAfterPrevious(player: PlayerUnderTest): Long? {
        player.skips.skip(PREVIOUS)
        advanceUntilIdle()
        return player.soundingTrack()
    }

    private suspend fun TestScope.trackAfterEnd(player: PlayerUnderTest): Long? {
        player.finishTrack()
        advanceUntilIdle()
        return player.soundingTrack()
    }

    /** A session whose queue has just ended at P5. */
    private fun TestScope.endedPlayer(mode: RepeatMode = RepeatMode.OFF): PlayerUnderTest {
        val player = playerUnderTest(queue, index = 4)
        player.finishTrack()
        advanceUntilIdle()
        return player.repeating(mode)
    }

    @Nested
    inner class Placing {
        @Test
        fun `leaves playback alone when a track is added`() =
            runTest {
                // Arrange
                val players = List(2) { playerUnderTest(queue, index = 1, positionMs = 60_000) }
                players.last().engine.isPlaying = false
                val playthroughIds = players.map { it.skips.playthroughId }

                // Act
                players.forEach { player -> EnqueueMode.entries.forEach { player.enqueue(X, it) } }
                advanceUntilIdle()

                // Assert
                assertThat(players.map { it.engine.currentIndex }).containsExactly(1, 1)
                assertThat(players.map { it.engine.currentPositionMs }).containsExactly(60_000L, 60_000L)
                assertThat(players.map { it.engine.isPlaying }).containsExactly(true, false).inOrder()
                assertThat(players.map { it.skips.playthroughId }).isEqualTo(playthroughIds)
                assertThat(players.flatMap { it.engine.started + it.engine.cued }).isEmpty()
            }

        @Test
        fun `saves both orders when tracks are added one after another`() =
            runTest {
                // Arrange
                val cases =
                    mapOf(
                        listOf(A to PLAY_NEXT, B to PLAY_NEXT) to listOf(1L, 2L, B, A, 3L, 4L, 5L),
                        listOf(A to APPEND, B to APPEND) to listOf(1L, 2L, 3L, 4L, 5L, A, B),
                        listOf(A to PLAY_NEXT, A to PLAY_NEXT) to listOf(1L, 2L, A, A, 3L, 4L, 5L),
                        listOf(4L to APPEND) to listOf(1L, 2L, 3L, 4L, 5L, 4L),
                        listOf(2L to PLAY_NEXT) to listOf(1L, 2L, 2L, 3L, 4L, 5L),
                        listOf(A to PLAY_NEXT, B to APPEND) to listOf(1L, 2L, A, 3L, 4L, 5L, B),
                    )

                // Act
                val saved =
                    cases.keys.map { actions ->
                        val player = playerUnderTest(queue, index = 1)
                        actions.forEach { (track, mode) -> player.enqueue(track, mode) }
                        listOf(player.savedOrder(), player.savedOriginalOrder())
                    }

                // Assert
                assertThat(saved).isEqualTo(cases.values.map { listOf(it, it) })
            }

        @Test
        fun `visits every copy in its place when the queue is walked`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1)
                listOf(A, A).forEach { player.enqueue(it, PLAY_NEXT) }
                player.enqueue(4L, APPEND)

                // Act
                val visited = List(6) { trackAfterNext(player) }

                // Assert
                assertThat(visited).containsExactly(A, A, 3L, 4L, 5L, 4L).inOrder()
            }

        @Test
        fun `places the track in both orders when shuffle is on`() =
            runTest {
                // Arrange
                val cases =
                    listOf(
                        Triple(4, listOf(X to PLAY_NEXT), listOf(3L, 5L, X, 1L, 4L, 2L)),
                        Triple(4, listOf(X to APPEND), listOf(3L, 5L, 1L, 4L, 2L, X)),
                        Triple(0, listOf(X to PLAY_NEXT), listOf(3L, 5L, 1L, X, 4L, 2L)),
                        Triple(0, listOf(A to PLAY_NEXT, B to PLAY_NEXT), listOf(3L, 5L, 1L, B, A, 4L, 2L)),
                    )
                val players = cases.map { playerUnderTest(queue, index = it.first).shuffled(ORDER_R) }

                // Act
                val orders =
                    cases.zip(players) { (_, actions, _), player ->
                        actions.forEach { (track, mode) -> player.enqueue(track, mode) }
                        player.savedOrder()
                    }
                players.forEach { it.shuffles.changeTo(isEnabled = false) }
                advanceUntilIdle()

                // Assert
                assertThat(orders).isEqualTo(cases.map { it.third })
                assertThat(players.map { it.savedOrder() })
                    .containsExactly(
                        listOf(1L, 2L, 3L, 4L, 5L, X),
                        listOf(1L, 2L, 3L, 4L, 5L, X),
                        listOf(1L, X, 2L, 3L, 4L, 5L),
                        listOf(1L, B, A, 2L, 3L, 4L, 5L),
                    ).inOrder()
            }

        @Test
        fun `shuffles the added track like any other when shuffle is turned on`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1)
                player.enqueue(X, PLAY_NEXT)

                // Act
                val orders =
                    List(20) {
                        player.shuffles.changeTo(isEnabled = true)
                        val order = player.savedOrder()
                        player.shuffles.changeTo(isEnabled = false)
                        order
                    }

                // Assert
                assertThat(orders.map { it.first() }.toSet()).containsExactly(2L)
                assertThat(orders.map { it.toSet() }.toSet()).containsExactly(setOf(1L, 2L, 3L, 4L, 5L, X))
                assertThat(orders.map { it.indexOf(X) }.toSet().size).isGreaterThan(1)
                assertThat(player.savedOrder()).containsExactly(1L, 2L, X, 3L, 4L, 5L).inOrder()
            }

        @Test
        fun `goes back to the added track when previous is requested after it`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1)
                player.enqueue(X, PLAY_NEXT)
                repeat(2) { trackAfterNext(player) }

                // Act
                val track = trackAfterPrevious(player)

                // Assert
                assertThat(track).isEqualTo(X)
            }
    }

    @Nested
    inner class Rejecting {
        @Test
        fun `fails without writing when there is no session`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0)
                player.engine.itemCount = 0
                val writes = player.repository.writeCount

                // Act
                val results = listOf(X, UNKNOWN).map { player.enqueue(it, PLAY_NEXT) }

                // Assert
                assertThat(results.distinct()).containsExactly(OperationResult.Failure(DomainError.NoActiveSession))
                assertThat(player.repository.writeCount).isEqualTo(writes)
                assertThat(player.engine.inserted).isEmpty()
            }

        @Test
        fun `fails and keeps the queue when the track is no longer in the library`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1)

                // Act
                val result = player.enqueue(UNKNOWN, APPEND)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("track", UNKNOWN)))
                assertThat(player.engine.itemCount).isEqualTo(5)
            }
    }

    @Nested
    inner class Walking {
        @Test
        fun `follows the repeat mode when the last track ends or is skipped`() =
            runTest {
                // Arrange
                val modes = listOf(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.ONE)
                val cases = EnqueueMode.entries.flatMap { place -> modes.map { place to it } }

                // Act
                val tracks =
                    cases.map { (place, mode) ->
                        val ending = playerUnderTest(queue, index = 4).repeating(mode)
                        val skipping = playerUnderTest(queue, index = 4).repeating(mode)
                        listOf(ending, skipping).forEach { it.enqueue(X, place) }
                        listOf(trackAfterEnd(ending), trackAfterNext(skipping))
                    }

                // Assert
                val expected = listOf(listOf(X, X), listOf(X, X), listOf(5L, X))
                assertThat(tracks).isEqualTo(expected + expected)
            }

        @Test
        fun `repeats, goes round or ends when the added track ends`() =
            runTest {
                // Arrange
                val players =
                    listOf(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.ONE).map { mode ->
                        playerUnderTest(queue, index = 4).also {
                            it.enqueue(X, APPEND)
                            trackAfterNext(it)
                            it.repeating(mode)
                        }
                    }

                // Act
                players.first().finishTrack()
                val following = players.drop(1).map { trackAfterEnd(it) }
                advanceUntilIdle()

                // Assert
                assertThat(players.first().skips.closure.isQueueEnded).isTrue()
                assertThat(trackOf(players.first().repository.currentQueueItemId)).isEqualTo(X)
                assertThat(following).containsExactly(1L, X).inOrder()
            }

        @Test
        fun `passes over the added track when it cannot be played`() =
            runTest {
                // Arrange
                val players =
                    List(3) {
                        playerUnderTest(queue, index = 1).also { player ->
                            player.enqueue(X, PLAY_NEXT)
                            player.engine.damaged = setOf(2)
                        }
                    }
                val (ending, skipping, returning) = players
                trackAfterNext(returning)

                // Act
                val tracks = listOf(trackAfterEnd(ending), trackAfterNext(skipping), trackAfterPrevious(returning))

                // Assert
                assertThat(tracks).containsExactly(3L, 3L, 2L).inOrder()
            }

        @Test
        fun `ends at the last track that sounded when the added one fails`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 4)
                player.enqueue(X, APPEND)
                player.engine.damaged = setOf(5)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `passes over every copy when the track is purged after adding it`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1)
                EnqueueMode.entries.forEach { player.enqueue(X, it) }
                queue.purgedTracks = setOf(X)

                // Act
                val visited = List(3) { trackAfterNext(player) }
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(visited).containsExactly(3L, 4L, 5L).inOrder()
                assertThat(player.skips.closure.isQueueEnded).isTrue()
            }

        @Test
        fun `starts a podcast where its rules say when it is reached`() =
            runTest {
                // Arrange
                val markers = mapOf(Z to 2_400_000L)
                val players = List(3) { playerUnderTest(queue, index = 1, markers = markers) }
                players.forEach { it.enqueue(Z, PLAY_NEXT) }
                val (skipping, returning, ending) = players
                repeat(2) { returning.skips.skip(NEXT) }
                advanceUntilIdle()

                // Act
                trackAfterNext(skipping)
                trackAfterPrevious(returning)
                trackAfterEnd(ending)

                // Assert
                assertThat(players.map { trackOf(it.repository.currentQueueItemId) }).containsExactly(Z, Z, Z)
                assertThat(players.map { it.engine.currentPositionMs })
                    .containsExactly(2_400_000L, 2_400_000L, 2_400_000L)
                    .inOrder()
                assertThat(players.map { it.repository.markers }.toSet()).containsExactly(markers)
            }

        @Test
        fun `goes on after a playing track that was purged when one is added`() =
            runTest {
                // Arrange
                val players = EnqueueMode.entries.map { it to playerUnderTest(queue, index = 2) }
                queue.purged = setOf(2)
                players.forEach { (mode, player) -> player.enqueue(X, mode) }

                // Act
                val visited = players.map { (_, player) -> List(3) { trackAfterNext(player) } }

                // Assert
                assertThat(visited).containsExactly(listOf(X, 4L, 5L), listOf(4L, 5L, X)).inOrder()
            }
    }

    @Nested
    inner class ClosedSession {
        @Test
        fun `stays stopped at the same point when a track is added`() =
            runTest {
                // Arrange
                val players = EnqueueMode.entries.map { it to playerUnderTest(queue, index = 1, positionMs = 60_000) }
                players.forEach { (_, player) -> player.stops.stop() }

                // Act
                players.forEach { (mode, player) -> player.enqueue(X, mode) }
                advanceUntilIdle()

                // Assert
                players.forEach { (_, player) -> player.assertSessionStoppedAt(index = 1, positionMs = 60_000) }
            }

        @Test
        fun `resumes the stopped track and then follows the enlarged queue`() =
            runTest {
                // Arrange
                val players = EnqueueMode.entries.map { it to playerUnderTest(queue, index = 1, positionMs = 60_000) }
                players.forEach { (mode, player) ->
                    player.stops.stop()
                    player.enqueue(X, mode)
                }

                // Act
                players.forEach { (_, player) -> player.stops.resume() }
                advanceUntilIdle()
                val resumedAt = players.map { (_, player) -> player.engine.currentPositionMs }
                val following = players.map { (_, player) -> trackAfterNext(player) }

                // Assert
                assertThat(resumedAt).containsExactly(60_000L, 60_000L)
                assertThat(following).containsExactly(X, 3L).inOrder()
            }

        @Test
        fun `stays ended but can go on when a track is added to an ended queue`() =
            runTest {
                // Arrange
                val player = endedPlayer()

                // Act
                player.enqueue(X, APPEND)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.skips.followingAfterEnd).containsExactly(5)
            }

        @Test
        fun `plays the added track when next is requested in an ended queue`() =
            runTest {
                // Arrange
                val cases = EnqueueMode.entries.flatMap { place -> RepeatMode.entries.map { place to it } }

                // Act
                val tracks =
                    cases.map { (place, mode) ->
                        val player = endedPlayer(mode)
                        player.enqueue(X, place)
                        trackAfterNext(player)
                    }

                // Assert
                assertThat(tracks.distinct()).containsExactly(X)
            }

        @Test
        fun `ends again without going on when the added track ends`() =
            runTest {
                // Arrange
                val player = endedPlayer()
                player.enqueue(X, APPEND)
                trackAfterNext(player)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.skips.closure.let { assertThat(it.isQueueEnded && !it.canContinue).isTrue() }
                assertThat(trackOf(player.repository.currentQueueItemId)).isEqualTo(X)
            }

        @Test
        fun `restarts the last track and then follows the repeat mode when previous is requested`() =
            runTest {
                // Arrange
                val players = listOf(RepeatMode.OFF, RepeatMode.ONE).map { endedPlayer(it) }
                players.forEach { it.enqueue(X, APPEND) }

                // Act
                val restarted = players.map { trackAfterPrevious(it) }
                val following = players.map { trackAfterEnd(it) }

                // Assert
                assertThat(restarted).containsExactly(5L, 5L)
                assertThat(following).containsExactly(X, 5L).inOrder()
            }

        @Test
        fun `goes on in the current order when shuffle changed after the end`() =
            runTest {
                // Arrange
                val players = listOf(APPEND, PLAY_NEXT).map { it to endedPlayer() }
                players.forEach { (mode, player) ->
                    player.shuffleInto(ORDER_S)
                    player.enqueue(X, mode)
                }

                // Act
                val tracks = players.map { (_, player) -> List(2) { trackAfterNext(player) } }

                // Assert
                assertThat(tracks).containsExactly(listOf(2L, 4L), listOf(X, 2L)).inOrder()
            }

        @Test
        fun `stays ended when the added track is damaged and the queue does not repeat`() =
            runTest {
                // Arrange
                val player = endedPlayer()
                player.enqueue(X, APPEND)
                player.engine.damaged = setOf(5)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.skips.closure.canContinue).isFalse()
            }

        @Test
        fun `goes to the first track when the added one cannot be played and the whole queue repeats`() =
            runTest {
                // Arrange
                val damaged = endedPlayer(RepeatMode.ALL)
                damaged.enqueue(X, APPEND)
                damaged.engine.damaged = setOf(5)

                // Act
                val track = trackAfterNext(damaged)

                // Assert
                assertThat(track).isEqualTo(1L)
            }
    }

    @Nested
    inner class InProgress {
        @Test
        fun `counts the pending taps over the enlarged queue when a burst is in progress`() =
            runTest {
                // Arrange
                val cases = listOf(Triple(1, PLAY_NEXT, 3L), Triple(3, APPEND, X))

                // Act
                val players =
                    cases.map { (index, mode, _) ->
                        val player = playerUnderTest(queue, index)
                        repeat(2) { player.skips.skip(NEXT) }
                        advanceTimeBy(200)
                        player.enqueue(X, mode)
                        advanceUntilIdle()
                        player
                    }

                // Assert
                assertThat(players.map { it.soundingTrack() }).isEqualTo(cases.map { it.third })
                assertThat(players.map { it.engine.started.size }).containsExactly(1, 1)
            }

        @Test
        fun `keeps what was already checked when a track moves it during a burst`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, damaged = setOf(2))
                player.skips.skip(NEXT)
                advanceTimeBy(PlayerUnderTest.CHECK_MS / 2)

                // Act
                player.enqueue(X, PLAY_NEXT)
                advanceUntilIdle()
                val tracks = listOf(player.soundingTrack(), trackAfterNext(player))

                // Assert
                assertThat(tracks).containsExactly(X, 4L).inOrder()
            }

        @Test
        fun `places the track after the one being prepared when another has just ended or failed`() =
            runTest {
                // Arrange
                val afterEnd = playerUnderTest(queue, index = 1)
                afterEnd.skips.progress.onFinished()
                afterEnd.engine.currentIndex = 2
                val afterFailure = playerUnderTest(queue, index = 2)
                afterFailure.failTrack()

                // Act
                listOf(afterEnd, afterFailure).forEach { it.enqueue(X, PLAY_NEXT) }
                afterEnd.skips.onTrackReady(2)
                advanceUntilIdle()
                val prepared = listOf(afterEnd, afterFailure).map { it.soundingTrack() }
                val following = listOf(afterEnd, afterFailure).map { trackAfterNext(it) }

                // Assert
                assertThat(afterEnd.savedOrder()).containsExactly(1L, 2L, 3L, X, 4L, 5L).inOrder()
                assertThat(afterFailure.savedOrder()).containsExactly(1L, 2L, 3L, 4L, X, 5L).inOrder()
                assertThat(prepared).containsExactly(3L, 4L).inOrder()
                assertThat(following).containsExactly(X, X)
            }

        @Test
        fun `does not retry the failed tracks when one is added in between`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, damaged = setOf(0, 2, 3, 4)).repeating(RepeatMode.ALL)
                player.shuffled(QueueOrder(listOf(2, 0, 1, 3, 4)))
                player.skips.progress.onFailed(2)

                // Act
                player.enqueue(X, PLAY_NEXT)

                // Assert
                assertThat(player.skips.progress.failedIndexes).containsExactly(3)
            }

        @Test
        fun `adds to the new queue when it is requested while loading it`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1)
                val loaded = Mutex(locked = true)
                launch {
                    player.enqueues.whileLoading {
                        loaded.lock()
                        player.engine.itemCount = 3
                    }
                }
                runCurrent()

                // Act
                val result = async { player.enqueue(X, APPEND) }
                runCurrent()
                val insertedBefore = player.engine.inserted
                loaded.unlock()
                result.await()

                // Assert
                assertThat(insertedBefore).isEmpty()
                assertThat(player.engine.itemCount).isEqualTo(4)
            }
    }

    private companion object {
        const val X = FakeActivePlaybackDao.FIRST_LIBRARY_TRACK
        const val A = X + 1
        const val B = X + 2
        const val Z = X + 3
        const val UNKNOWN = 999L

        /** P3, P5, P1, P4, P2. */
        val ORDER_R = QueueOrder(listOf(2, 4, 0, 3, 1))

        /** P5, P2, P4, P1, P3. */
        val ORDER_S = QueueOrder(listOf(4, 1, 3, 0, 2))
    }
}
