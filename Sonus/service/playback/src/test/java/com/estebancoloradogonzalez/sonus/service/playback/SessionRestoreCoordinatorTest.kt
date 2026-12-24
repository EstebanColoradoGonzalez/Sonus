package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.FIRST_LIBRARY_TRACK
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** The queue is P1 to P5 and the session was left at 1:20 of P2, unless a test says otherwise. */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionRestoreCoordinatorTest {
    private val queue = FakeActivePlaybackDao(List(5) { MUSIC }, library = listOf(MUSIC))

    private fun savedAt(
        index: Int = 1,
        positionMs: Long = LEFT_MS,
        status: ResumeStatus = ResumeStatus.PAUSED,
        markers: Map<Long, Long> = emptyMap(),
        tracks: FakeActivePlaybackDao = queue,
    ): FakeSessionRepository =
        FakeSessionRepository(markers, tracks).apply {
            currentQueueItemId = queueItemId(index)
            this.positionMs = positionMs
            resumeStatus = status
        }

    /** Opens the app over what [repository] saved and lets the restoration finish. */
    private suspend fun TestScope.restored(
        repository: FakeSessionRepository,
        damaged: Set<Int> = emptySet(),
        prepare: (PlayerUnderTest) -> Unit = {},
    ): PlayerUnderTest {
        val player = reopenedPlayer(queue, repository, damaged)
        prepare(player)
        player.restores.restore(isWanted = { true })
        advanceUntilIdle()
        return player
    }

    @Nested
    inner class Paused {
        @Test
        fun `comes back where it was without sounding or writing when it was paused`() =
            runTest {
                // Arrange
                val repository = savedAt()

                // Act
                val player = restored(repository)

                // Assert
                assertThat(player.skips.displayedPoint.index).isEqualTo(1)
                assertThat(player.engine.currentPositionMs).isEqualTo(LEFT_MS)
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.engine.isSilent).isFalse()
                assertThat(player.engine.claimCount).isEqualTo(0)
                assertThat(player.skips.closure.areControlsWithdrawn).isTrue()
                assertThat(repository.writeCount).isEqualTo(0)
            }

        @Test
        fun `shows its point when the file is still being checked`() =
            runTest {
                // Arrange
                val player = reopenedPlayer(queue, savedAt())

                // Act
                player.restores.restore(isWanted = { true })

                // Assert
                assertThat(player.skips.isRestoring).isTrue()
                assertThat(player.skips.isPlaybackExpected).isFalse()
                assertThat(player.skips.displayedPoint.positionMs).isEqualTo(LEFT_MS)
            }

        @Test
        fun `sounds from its point when the Listener plays before it is ready`() =
            runTest {
                // Arrange
                val player = reopenedPlayer(queue, savedAt())
                player.restores.restore(isWanted = { true })

                // Act
                player.skips.onPlayRequestChanged(isRequested = true)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to LEFT_MS)
                assertThat(player.engine.isPlaying).isTrue()
            }

        @Test
        fun `goes to the next track when the Listener skips before it is ready`() =
            runTest {
                // Arrange
                val player = reopenedPlayer(queue, savedAt())
                player.restores.restore(isWanted = { true })

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(index = 2)
            }

        @Test
        fun `recovers what a periodic save left when the app was closed while it sounded`() =
            runTest {
                // Arrange
                val closed = playerUnderTest(queue, index = 1, positionMs = LEFT_MS)
                closed.points.onSoundingChanged(isSounding = true)
                testScheduler.advanceTimeBy(ListeningPointCoordinator.SAVE_INTERVAL_MS + 1)
                closed.points.onSoundingChanged(isSounding = false)

                // Act
                val player = restored(closed.repository)

                // Assert
                assertThat(player.engine.started).containsExactly(1 to LEFT_MS)
                assertThat(player.engine.isPlaying).isFalse()
            }
    }

    @Nested
    inner class Stopped {
        @Test
        fun `comes back where it was without opening its file when it was stopped`() =
            runTest {
                // Arrange
                val repository = savedAt(status = ResumeStatus.STOPPED)

                // Act
                val player = restored(repository)

                // Assert
                player.assertSessionStoppedAt(index = 1, positionMs = LEFT_MS)
                assertThat(player.engine.cued).isEmpty()
                assertThat(repository.writeCount).isEqualTo(0)
            }

        @Test
        fun `sounds from its point when it is resumed, and is saved as paused`() =
            runTest {
                // Arrange
                val player = restored(savedAt(status = ResumeStatus.STOPPED))

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to LEFT_MS)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            }

        @Test
        fun `starts the last track again when the queue had ended`() =
            runTest {
                // Arrange
                val closed = playerUnderTest(queue, index = 4, positionMs = 3_599_000)
                closed.finishTrack()
                val player = restored(closed.repository)
                val stoppedAt = player.skips.closure.stoppedAt

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(stoppedAt?.index to stoppedAt?.positionMs).isEqualTo(4 to 0L)
                assertThat(player.engine.started).containsExactly(4 to 0L)
            }

        @Test
        fun `finishes the track when it was stopped at its very end`() =
            runTest {
                // Arrange
                val player = restored(savedAt(positionMs = DURATION_MS, status = ResumeStatus.STOPPED))

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(index = 2)
            }

        @Test
        fun `starts the next track with its notice when the file is gone`() =
            runTest {
                // Arrange
                val player = restored(savedAt(status = ResumeStatus.STOPPED), damaged = setOf(1))
                val before = player.notices

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(before).isEmpty()
                assertThat(player.notices).hasSize(1)
                player.assertSoundsFromStart(index = 2)
            }
    }

    @Nested
    inner class QueueAndModes {
        @Test
        fun `recovers both orders and the modes when the queue was shuffled`() =
            runTest {
                // Arrange
                val order = QueueOrder(listOf(1, 3, 0, 4, 2))
                val repository =
                    savedAt().apply {
                        isShuffled = true
                        repeatMode = RepeatMode.ALL
                        playbackOrder = order.positions.map(::queueItemId)
                    }

                // Act
                val player = restored(repository)

                // Assert
                assertThat(player.engine.shuffledOrder).isEqualTo(order)
                assertThat(player.engine.repeatMode).isEqualTo(RepeatMode.ALL)
                assertThat(player.loadedQueue.entries?.map { it.queueItemId })
                    .containsExactlyElementsIn(List(5, ::queueItemId)).inOrder()
            }
    }

    @Nested
    inner class UnplayableTrack {
        @Test
        fun `points at the next playable one when the current one is marked`() =
            runTest {
                // Arrange
                queue.mark(trackId(1), TrackAvailability.MISSING)
                val players = ResumeStatus.entries.map { savedAt(status = it) }

                // Act
                val restored = players.map { restored(it) }

                // Assert
                assertThat(restored.map { it.skips.displayedPoint.index }).containsExactly(2, 2)
                assertThat(restored.map { it.skips.displayedPoint.positionMs }).containsExactly(0L, 0L)
                assertThat(players.map { it.currentQueueItemId }.distinct()).containsExactly(queueItemId(2))
                assertThat(players.map { it.resumeStatus }).containsExactlyElementsIn(ResumeStatus.entries).inOrder()
                assertThat(restored.flatMap { it.notices }).isEmpty()
            }

        @Test
        fun `leaves the next one paused with its notice when the file fails`() =
            runTest {
                // Arrange
                val repository = savedAt()

                // Act
                val player = restored(repository, damaged = setOf(1))

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 0L)
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.notices).hasSize(1)
                assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(2))
                assertThat(repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            }

        @Test
        fun `ends the queue when every file fails`() =
            runTest {
                // Arrange
                val repository = savedAt()

                // Act
                val player = restored(repository, damaged = (0..4).toSet())

                // Assert
                assertThat(player.skips.closure.isQueueEnded).isTrue()
                assertThat(player.notices).containsExactly(SkipNotice.NothingPlayable)
            }
    }

    @Nested
    inner class Position {
        @Test
        fun `stays at the very end and finishes the track when it is played`() =
            runTest {
                // Arrange
                val player = restored(savedAt(positionMs = DURATION_MS))
                val wasHeld = player.seeks.isHeldAtEnd
                val writes = player.repository.writeCount

                // Act
                player.resume()
                advanceUntilIdle()

                // Assert
                assertThat(wasHeld).isTrue()
                assertThat(writes).isEqualTo(0)
                assertThat(player.engine.currentIndex).isEqualTo(2)
            }

        @Test
        fun `finishes the track at its end when it is played before it is ready`() =
            runTest {
                // Arrange
                val podcasts = FakeActivePlaybackDao(listOf(PODCAST, PODCAST))
                val repository =
                    savedAt(0, DURATION_MS, markers = mapOf(trackId(0) to 5_000L), tracks = podcasts)
                val player = reopenedPlayer(podcasts, repository)
                player.restores.restore(isWanted = { true })

                // Act
                player.skips.onPlayRequestChanged(isRequested = true)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(index = 1)
                assertThat(repository.markers).isEmpty()
            }

        @Test
        fun `goes back to the beginning, and saves it, when the file is shorter or does not allow seeking`() =
            runTest {
                // Arrange
                val repositories = List(2) { savedAt() }

                // Act
                val shorter = restored(repositories.first()) { it.engine.durationMs = 60_000 }
                val fixed = restored(repositories.last()) { it.engine.isSeekable = false }

                // Assert
                assertThat(listOf(shorter, fixed).map { it.engine.started }.distinct())
                    .containsExactly(listOf(1 to 0L))
                assertThat(repositories.map { it.positionMs }).containsExactly(0L, 0L)
            }
    }

    @Nested
    inner class NothingToRestore {
        @Test
        fun `fails and leaves the engine empty when nothing was played, is playable or can be read`() =
            runTest {
                // Arrange
                val marked = FakeActivePlaybackDao(List(5) { MUSIC }, unsupported = (0..4).toSet())
                val repositories =
                    listOf(
                        FakeSessionRepository(queue = queue),
                        savedAt(tracks = marked),
                        savedAt().apply { cannotBeRead = true },
                    )
                val players = repositories.map { reopenedPlayer(queue, it) }

                // Act
                val results = players.map { it.restores.restore(isWanted = { true }) }

                // Assert
                assertThat(results.distinct()).containsExactly(OperationResult.Failure(DomainError.NoActiveSession))
                assertThat(players.map { it.engine.itemCount }.distinct()).containsExactly(0)
                assertThat(repositories.map { it.writeCount }.distinct()).containsExactly(0)
            }

        @Test
        fun `changes nothing when a session is loaded`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 3, positionMs = LEFT_MS)

                // Act
                val result = player.restores.restore(isWanted = { true })

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(player.engine.currentIndex).isEqualTo(3)
                assertThat(player.engine.isPlaying).isTrue()
            }
    }

    @Nested
    inner class Meanwhile {
        @Test
        fun `loads nothing when another queue is about to be played`() =
            runTest {
                // Arrange
                val repository = savedAt().apply { readingMs = 100 }
                val player = reopenedPlayer(queue, repository)
                var isWanted = true
                val restoration = async { player.restores.restore { isWanted } }
                runCurrent()

                // Act
                isWanted = false
                val result = restoration.await()

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(player.engine.itemCount).isEqualTo(0)
            }

        @Test
        fun `adds the track to the restored queue when it is enqueued`() =
            runTest {
                // Arrange
                val repository = savedAt().apply { readingMs = 100 }
                val player = reopenedPlayer(queue, repository)
                val restoration = async { player.restores.restore { true } }
                runCurrent()

                // Act
                val result = player.enqueues.enqueue(PlayerCommand.Enqueue(FIRST_LIBRARY_TRACK, EnqueueMode.PLAY_NEXT))
                restoration.await()
                advanceUntilIdle()

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(player.loadedQueue.trackIdAt(2)).isEqualTo(FIRST_LIBRARY_TRACK)
                assertThat(player.engine.started).containsExactly(1 to LEFT_MS)
            }

        @Test
        fun `rejects the track to add when there was nothing to restore`() =
            runTest {
                // Arrange
                val repository = FakeSessionRepository(queue = queue).apply { readingMs = 100 }
                val player = reopenedPlayer(queue, repository)
                val restoration = async { player.restores.restore { true } }
                runCurrent()

                // Act
                val result = player.enqueues.enqueue(PlayerCommand.Enqueue(FIRST_LIBRARY_TRACK, EnqueueMode.APPEND))
                restoration.await()

                // Assert
                assertThat(result).isEqualTo(OperationResult.Failure(DomainError.NoActiveSession))
            }

        @Test
        fun `is saved as paused at once when the stopped session is asked to sound`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = LEFT_MS)
                player.stops.stop()

                // Act
                player.stops.resume()

                // Assert
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
                assertThat(player.repository.positionMs).isEqualTo(LEFT_MS)
            }
    }

    private companion object {
        const val LEFT_MS = 80_000L
        const val DURATION_MS = 3_600_000L
    }
}
