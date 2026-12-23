package com.estebancoloradogonzalez.sonus.service.playback

/**
 * How the active session is closed, if it is: stopped by the Listener, who can resume it (US-017), or with
 * its queue exhausted (US-015 RN-08). Runtime state shared by the coordinators, confined to the main thread.
 */
class SessionClosure {
    /** Where the Listener stopped the session, or `null` when it is not stopped. */
    var stoppedAt: PlaybackPoint? = null
        private set

    /** The queue was exhausted and the session is at its last playable track. */
    var isQueueEnded = false
        private set

    /** A track was added after the queue ended, so it can go on from there (US-020 RN-06). */
    var canContinue = false
        private set

    /** The system controls were withdrawn and must not come back until a track is about to play. */
    var areControlsWithdrawn = false
        private set

    val isOpen: Boolean
        get() = stoppedAt == null && !isQueueEnded

    fun stop(point: PlaybackPoint) {
        stoppedAt = point
        isQueueEnded = false
        canContinue = false
        areControlsWithdrawn = true
    }

    /** Keeps the system controls as they are: withdrawn if the session was stopped. */
    fun endQueue() {
        stoppedAt = null
        isQueueEnded = true
        canContinue = false
    }

    /** A track was added to the queue: once ended, it can go on until a track sounds or it ends again. */
    fun onEnqueued() {
        canContinue = isQueueEnded
    }

    fun reopen() {
        stoppedAt = null
        isQueueEnded = false
        canContinue = false
        areControlsWithdrawn = false
    }
}
