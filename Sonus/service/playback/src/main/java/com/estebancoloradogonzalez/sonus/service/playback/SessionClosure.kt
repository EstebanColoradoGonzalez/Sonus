package com.estebancoloradogonzalez.sonus.service.playback

/**
 * How the active session is closed, if it is: stopped by the Listener, who can resume it (US-017), or with
 * its queue exhausted (US-015 RN-08). Runtime state shared by the coordinators, confined to the main thread.
 */
@Suppress("TooManyFunctions") // One function per event that closes, opens or changes the session.
class SessionClosure {
    /** Where the Listener stopped the session, or `null` when it is not stopped. */
    var stoppedAt: PlaybackPoint? = null
        private set

    /** The queue was exhausted and the session is at its last playable track. */
    var isQueueEnded = false
        private set

    /** The tracks added after the queue ended that are still in it. */
    private var addedAfterEnd: List<LoadedEntry> = emptyList()

    /** A track was moved after the queue ended. */
    private var isReorderedAfterEnd = false

    /** A track was added (US-020 RN-06) or moved (US-022 RN-06) after the queue ended, so it can go on from there. */
    val canContinue: Boolean
        get() = addedAfterEnd.isNotEmpty() || isReorderedAfterEnd

    /**
     * Every track was removed but the current one, which had already left the library: the session is closed as soon as
     * it is left (US-021 RN-11).
     */
    var isQueueEmptied = false
        private set

    /** The system controls are not shown and must not be until a track is about to play (US-027 RN-06). */
    var areControlsWithdrawn = true
        private set

    val isOpen: Boolean
        get() = stoppedAt == null && !isQueueEnded

    fun stop(point: PlaybackPoint) {
        stoppedAt = point
        isQueueEnded = false
        forgetChangesAfterEnd()
        areControlsWithdrawn = true
    }

    /** Keeps the system controls as they are: withdrawn if the session was stopped. */
    fun endQueue() {
        stoppedAt = null
        isQueueEnded = true
        forgetChangesAfterEnd()
    }

    /** The track of [entry] was added: once ended, the queue can go on until a track sounds or it ends again. */
    fun onEnqueued(entry: LoadedEntry) {
        isQueueEmptied = false
        if (isQueueEnded) {
            addedAfterEnd += entry
        }
    }

    /** The track of [entry] was removed: it no longer lets an ended queue go on (US-021 Scenario 9). */
    fun onRemoved(entry: LoadedEntry) {
        addedAfterEnd -= entry
    }

    /** A track was moved: once ended, the queue can go on until a track sounds or it ends again (US-022 RN-06). */
    fun onReordered() {
        isReorderedAfterEnd = isQueueEnded
    }

    /** The queue changed, so the point where the session was stopped is now at [index]. */
    fun relocateStop(index: Int) {
        stoppedAt = stoppedAt?.copy(index = index)
    }

    fun onQueueEmptied() {
        isQueueEmptied = true
    }

    /** The session goes on; its controls come back when a track is about to play. */
    fun reopen() {
        stoppedAt = null
        isQueueEnded = false
        forgetChangesAfterEnd()
        isQueueEmptied = false
    }

    /** A track is about to play. */
    fun showControls() {
        areControlsWithdrawn = false
    }

    /** Nothing is left to control. */
    fun withdrawControls() {
        areControlsWithdrawn = true
    }

    private fun forgetChangesAfterEnd() {
        addedAfterEnd = emptyList()
        isReorderedAfterEnd = false
    }
}
