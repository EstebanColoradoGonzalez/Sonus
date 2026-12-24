package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns adding tracks to the active queue (US-020, `TRG-QUEUE-01`): places them in both orders with the pure
 * `QueueOrder.inserting` policy, adds them to the [SkipEngine] without altering what is playing and persists them
 * right away through [SessionPersistenceCoordinator]. Confined to the main thread, like the engine.
 *
 * [queueLock] is shared with [TrackRemovalCoordinator] and [TrackReorderCoordinator]: the queue changes once at a time.
 */
class TrackEnqueueCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val loadedQueue: LoadedQueue,
    private val session: SessionPersistenceCoordinator,
    private val queueLock: Mutex,
) {
    /** Runs [load], which replaces the whole queue, in its turn: tracks added right after go to the new one (RN-09). */
    suspend fun <T> whileLoading(load: suspend () -> T): T = queueLock.withLock { load() }

    /** Adds a track, in the order requested. Without a session nothing changes, not even the saved queue. */
    suspend fun enqueue(command: PlayerCommand.Enqueue): OperationResult<Unit> =
        queueLock.withLock {
            if (engine.itemCount == 0) {
                return@withLock OperationResult.Failure(DomainError.NoActiveSession)
            }
            val track =
                loadedQueue.trackView(command.trackId)?.takeIf { it.availability != TrackAvailability.MISSING }
                    ?: return@withLock OperationResult.Failure(DomainError.EntityNotFound(TRACK, command.trackId))
            // The current track is the one the surfaces show, also during a burst (RN-07).
            val insertion = engine.order.inserting(skips.displayedPoint.index, command.mode)
            // Everything is relocated before touching the engine: the event it raises publishes the state.
            val entry = loadedQueue.onInserted(insertion.index, track.id)
            skips.progress.onInserted(insertion)
            skips.burst?.onInserted(insertion)
            skips.closure.onEnqueued(entry)
            engine.insert(insertion, track.uri)
            skips.updateEnd()
            session.persistEnqueued(command.trackId, insertion)
            OperationResult.Success(Unit)
        }

    private companion object {
        const val TRACK = "track"
    }
}
