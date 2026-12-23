package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval

/**
 * How far the session has got in its queue: the current run of a track, the last one that could be played and
 * the ones that failed in a row. Runtime state of [TrackSkipCoordinator], confined to the main thread.
 */
class QueueProgress {
    /** Identifies the current run of a track: changes when the track changes or restarts, not on a seek. */
    var playthroughId = 0L
        private set

    /** Last queue position that proved to be playable. */
    var lastReadyIndex: Int? = null
        private set

    /** Positions that failed since a track last reached its end or the Listener chose one (US-018 RN-05). */
    var failedIndexes: Set<Int> = emptySet()
        private set

    /** Queue position the durable session points at, or `null` when its run is over and none has followed yet. */
    var registeredIndex: Int? = null
        private set

    /** A new queue replaces the active one, starting at [index]. */
    fun onLoaded(index: Int) {
        lastReadyIndex = null
        onStarted(index)
    }

    /**
     * A new run of the track at [index] begins, already registered in the durable session. [followsFailure] tells that
     * it replaces one that failed, so the ones that failed in a row still count.
     */
    fun onStarted(
        index: Int,
        followsFailure: Boolean = false,
    ) {
        registeredIndex = index
        if (!followsFailure) {
            failedIndexes = emptySet()
        }
        playthroughId++
    }

    /** The track at [index] can be played. Returns whether it is a new run, still to be registered. */
    fun onReady(index: Int): Boolean {
        lastReadyIndex = index
        val isNewRun = index != registeredIndex
        if (isNewRun) {
            registeredIndex = index
            playthroughId++
        }
        return isNewRun
    }

    /** The current track reached its end: whatever follows is a new run, even of the same track (RN-06). */
    fun onFinished() {
        registeredIndex = null
        failedIndexes = emptySet()
    }

    /** The track at [index] failed, whether or not it had started to sound. */
    fun onFailed(index: Int) {
        registeredIndex = null
        failedIndexes += index
    }

    /** A track was added: every position keeps referring to the same track. */
    fun onInserted(insertion: QueueInsertion) {
        lastReadyIndex = lastReadyIndex?.let(insertion::relocate)
        registeredIndex = registeredIndex?.let(insertion::relocate)
        failedIndexes = failedIndexes.map(insertion::relocate).toSet()
    }

    /** A track was removed: every position keeps referring to the same track, and its own is forgotten. */
    fun onRemoved(removal: QueueRemoval) {
        lastReadyIndex = lastReadyIndex?.let(removal::relocate)
        registeredIndex = registeredIndex?.let(removal::relocate)
        failedIndexes = failedIndexes.mapNotNull(removal::relocate).toSet()
    }

    /** A track was moved: every position keeps referring to the same track. */
    fun onMoved(move: QueueMove) {
        lastReadyIndex = lastReadyIndex?.let(move::relocate)
        registeredIndex = registeredIndex?.let(move::relocate)
        failedIndexes = failedIndexes.map(move::relocate).toSet()
    }
}
