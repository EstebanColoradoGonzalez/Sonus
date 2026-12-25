package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveSuccessor
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns removing tracks from the active queue (US-021, `TRG-QUEUE-02`). Removing the current one leaves it first for the
 * track that the pure `resolveSuccessor` policy says, so the [SkipEngine] never loses the track it is at nor chooses
 * another by itself. Without tracks left, the session is closed. Confined to the main thread, like the engine.
 *
 * It also takes out every copy of a track whose file was deleted (US-038 RN-09), for [PlaybackTrackWithdrawal].
 *
 * [queueLock] is shared with [TrackEnqueueCoordinator] and [TrackReorderCoordinator]: the queue changes once at a time.
 */
class TrackRemovalCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val seeks: TrackSeekCoordinator,
    private val loadedQueue: LoadedQueue,
    private val session: SessionPersistenceCoordinator,
    private val queueLock: Mutex,
) {
    /** Removes the place requested. Changes nothing when it already left the queue. */
    suspend fun remove(command: PlayerCommand.RemoveFromQueue): OperationResult<Unit> =
        queueLock.withLock {
            if (engine.itemCount == 0) {
                return@withLock OperationResult.Failure(DomainError.NoActiveSession)
            }
            val index = loadedQueue.entries.orEmpty().indexOfFirst { it.queueItemId == command.queueItemId }
            val saved = session.savedQueue()
            val removed =
                saved.getOrNull(index)
                    ?: return@withLock OperationResult.Failure(DomainError.EntityNotFound(ITEM, command.queueItemId))
            val successor = awaitSuccessor(index, saved)
            // Nothing suspends from here until everything has changed: it all refers to what is playing now.
            val cut = if (index == skips.displayedPoint.index) skips.currentCut else null
            val isLast = saved.count { it != null } == 1
            when {
                isLast && (successor.isNeeded || skips.isNavigating || !skips.closure.isOpen) -> skips.closeSession()
                else -> {
                    successor.destination?.let { leaveCurrent(index, it, successor.positionMs, saved) }
                    takeOut(index)
                    skips.burst?.releaseRemovedCheck()
                    if (successor.destination is SkipResolution.PlayTrack) {
                        skips.launchEntry()
                    }
                    if (isLast) {
                        skips.onQueueEmptied()
                    }
                }
            }
            session.persistRemoved(removed, cut, successor.destination?.let { saved[it.index] }, successor.positionMs)
            OperationResult.Success(Unit)
        }

    /** What is saved at each place of the loaded queue, `null` when its track left the library. */
    suspend fun savedQueue(): List<ActivePlaybackItem?> = session.savedQueue()

    /**
     * Removes every copy of [trackId], which has just left the library, from a queue that was [saved] like that before.
     * If it is the current track, another one takes over like in [remove], but never another copy, and its listening
     * point is not saved (US-038 RN-09). Returns whether there was any. To be called holding [queueLock].
     */
    suspend fun removeCopies(
        trackId: Long,
        saved: List<ActivePlaybackItem?>,
    ): Boolean {
        val isLoaded = engine.itemCount > 0
        val copies = loadedQueue.entries.orEmpty().indices.filter { isLoaded && loadedQueue.trackIdAt(it) == trackId }
        if (copies.isNotEmpty()) {
            leaveCopies(copies, awaitDeparture(copies, saved))
        }
        return copies.isNotEmpty()
    }

    private suspend fun leaveCopies(
        copies: List<Int>,
        departure: Departure,
    ) {
        val (current, left, successor) = departure
        // Nothing suspends from here until everything has changed: it all refers to what is playing now.
        val isLast = left.indices.none { it != current && left[it] != null }
        when {
            isLast && (current != null || skips.isNavigating || !skips.closure.isOpen) -> skips.closeSession()
            else -> {
                if (current != null && successor.destination != null) {
                    leaveCurrent(current, successor.destination, successor.positionMs, left)
                }
                // From the last one, so the places of the others stay the same.
                copies.asReversed().forEach(::takeOut)
                skips.burst?.releaseRemovedCheck()
                if (successor.destination is SkipResolution.PlayTrack) {
                    skips.launchEntry()
                }
                if (isLast) {
                    skips.onQueueEmptied()
                }
                if (current != null) {
                    // The purge left the saved session at the next place, which may not be this one. The others save
                    // themselves.
                    skips.closure.stoppedAt?.let { session.persistStop(it.index, it.positionMs, cut = null) }
                }
            }
        }
    }

    /** How the session leaves the [copies] of a track, read again if playback moved in or out of them meanwhile. */
    private suspend fun awaitDeparture(
        copies: List<Int>,
        saved: List<ActivePlaybackItem?>,
    ): Departure {
        while (true) {
            val current = skips.displayedPoint.index.takeIf { it in copies }
            val left = saved.mapIndexed { index, item -> item.takeIf { index == current || index !in copies } }
            val successor = current?.let { awaitSuccessor(it, left) } ?: Successor(isNeeded = false, null, 0L)
            if (current == skips.displayedPoint.index.takeIf { it in copies }) {
                return Departure(current, left, successor)
            }
        }
    }

    /** What takes the place of the track at [index], read again if playback moved while reading where it starts. */
    private suspend fun awaitSuccessor(
        index: Int,
        saved: List<ActivePlaybackItem?>,
    ): Successor {
        while (true) {
            val destination = destinationWithout(index, saved)
            val item = (destination as? SkipResolution.PlayTrack)?.let { saved[it.index] }
            val positionMs = item?.let { session.startPositionMsOf(it.trackId) } ?: 0L
            if (destination == destinationWithout(index, saved)) {
                return Successor(index == skips.displayedPoint.index, destination, positionMs)
            }
        }
    }

    /** Where the session goes, or `null` when the track at [index] is not the current one or is the only one. */
    private fun destinationWithout(
        index: Int,
        saved: List<ActivePlaybackItem?>,
    ): SkipResolution.Settled? {
        val order = engine.order.savedIn(saved)
        return if (index == skips.displayedPoint.index && order.positions.size > 1) {
            resolveSuccessor(index, saved.playability(), engine.repeatMode, order)
        } else {
            null
        }
    }

    /** Moves the session from the track at [index], still in the queue, to its [destination]. */
    private fun leaveCurrent(
        index: Int,
        destination: SkipResolution.Settled,
        positionMs: Long,
        saved: List<ActivePlaybackItem?>,
    ) {
        val isOpen = skips.isNavigating || skips.closure.isOpen
        when {
            destination is SkipResolution.EndQueue -> skips.endQueueAt(destination.lastPlayableIndex)
            isOpen -> {
                val fallback = engine.order.savedIn(saved).closestTo(index)
                skips.prepareEntry(SkipOrigin(destination.index, positionMs, entryFallback = fallback))
            }
            else -> skips.stopAt(PlaybackPoint(destination.index, positionMs, durationMs = 0L))
        }
    }

    /**
     * Removes the track at [index], which is no longer the current one. A burst that was checking it keeps waiting
     * until it is released.
     */
    private fun takeOut(index: Int) {
        if (engine.currentIndex == index) {
            // A burst is checking it in silence: the engine goes back to where the burst began.
            skips.burst?.let { engine.cue(it.origin.index) }
        }
        val removal = engine.order.removing(index)
        // Everything is relocated before touching the engine: the event it raises publishes the state.
        loadedQueue.onRemoved(index)?.let(skips.closure::onRemoved)
        skips.onRemoved(removal)
        seeks.onRemoved(removal)
        engine.remove(removal)
    }

    /** [isNeeded] tells that the current track is the one removed; [destination] is `null` when it is the only one. */
    private data class Successor(
        val isNeeded: Boolean,
        val destination: SkipResolution.Settled?,
        val positionMs: Long,
    )

    /** The copy at [current] is the current track, if any is, and [left] is the queue without the other copies. */
    private data class Departure(
        val current: Int?,
        val left: List<ActivePlaybackItem?>,
        val successor: Successor,
    )

    private companion object {
        const val ITEM = "queue_item"
    }
}

/** This order without the tracks that are no longer in the library. */
private fun QueueOrder.savedIn(saved: List<ActivePlaybackItem?>): QueueOrder =
    QueueOrder(positions.filter { saved.getOrNull(it) != null })

private val SkipResolution.Settled.index: Int
    get() =
        when (this) {
            is SkipResolution.Playable -> index
            is SkipResolution.EndQueue -> lastPlayableIndex
        }
