package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns moving tracks within the active queue (US-022, `TRG-QUEUE-03`): places them with the pure `QueueOrder.moving`
 * policy, moves them in the [SkipEngine] without altering what is playing and persists both orders right away through
 * [SessionPersistenceCoordinator]. Confined to the main thread, like the engine.
 *
 * [queueLock] is shared with [TrackEnqueueCoordinator] and [TrackRemovalCoordinator]: the queue changes once at a time.
 */
class TrackReorderCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val seeks: TrackSeekCoordinator,
    private val loadedQueue: LoadedQueue,
    private val session: SessionPersistenceCoordinator,
    private val queueLock: Mutex,
) {
    /** Applies the order requested. Changes nothing when the queue is not the one that was reordered. */
    suspend fun reorder(command: PlayerCommand.ReorderQueue): OperationResult<Unit> =
        queueLock.withLock {
            if (engine.itemCount == 0) {
                return@withLock OperationResult.Failure(DomainError.NoActiveSession)
            }
            // The tracks that are no longer in the library keep their place, but whoever reorders cannot see them.
            val ids = session.savedQueue().map { it?.queueItemId }
            // Nothing suspends from here until everything has changed: it all refers to what is playing now.
            val order = engine.order
            val current = order.positions.mapNotNull(ids::getOrNull)
            val requested = command.orderedQueueItemIds
            val moved = command.movedQueueItemId
            if (moved !in current || requested.size != current.size || requested - moved != current - moved) {
                return@withLock OperationResult.Failure(DomainError.ReorderMismatch)
            }
            if (requested != current) {
                val successor = requested.getOrNull(requested.indexOf(moved) + 1)?.let(ids::indexOf)
                val isShuffled = engine.shuffledOrder != null
                val move = order.moving(ids.indexOf(moved), successor, isShuffled)
                // Everything is relocated before touching the engine: the event it raises publishes the state.
                loadedQueue.onMoved(move)
                skips.onMoved(move)
                seeks.onMoved(move)
                engine.move(move)
                session.persistReordered(move.order)
            }
            OperationResult.Success(Unit)
        }
}
