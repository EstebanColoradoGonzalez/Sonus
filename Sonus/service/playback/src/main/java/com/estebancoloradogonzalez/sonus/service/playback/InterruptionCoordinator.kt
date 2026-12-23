package com.estebancoloradogonzalez.sonus.service.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Decides what follows when another app takes the audio (US-027). The engine already goes silent and comes back by
 * itself; this saves the session at that moment and limits how long it may wait. The wait is not kept anywhere: it
 * lasts while the engine is interrupted and a track is expected to sound, so pausing, stopping or ending the queue
 * finishes it (RN-04). Confined to the main thread, like the engine.
 *
 * [now] must count the time the device is asleep.
 */
class InterruptionCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val session: SessionPersistenceCoordinator,
    private val points: ListeningPointCoordinator,
    private val scope: CoroutineScope,
    private val now: () -> Long,
) {
    /** When the audio was lost, or `null` once a track sounds again or nothing is expected to. */
    private var interruptedAtMs: Long? = null
    private var limit: Job? = null

    /** Whether a track goes on by itself as soon as the other app finishes. */
    val isWaiting: Boolean
        get() = engine.isInterrupted && skips.isPlaybackExpected

    private val hasExceededLimit: Boolean
        get() = interruptedAtMs.let { it != null && now() - it > WAIT_LIMIT_MS }

    /** The engine changed; [isSounding] tells whether the current track is heard. To be called after any change. */
    fun onEngineChanged(isSounding: Boolean) {
        when {
            isWaiting -> startLimit()
            isSounding || !engine.isPlayRequested -> forget()
            // The audio is back but nothing sounds yet: another interruption goes on with the same limit (RN-03).
            else -> stopLimit()
        }
    }

    private fun startLimit() {
        if (limit != null) {
            return
        }
        val startMs = interruptedAtMs ?: now().also { interruptedAtMs = it }
        limit =
            scope.launch {
                // The limit itself is still in time.
                delay(startMs + WAIT_LIMIT_MS - now() + 1)
                giveUp()
            }
    }

    private fun stopLimit() {
        limit?.cancel()
        limit = null
    }

    private fun forget() {
        stopLimit()
        interruptedAtMs = null
    }

    /** The other app took too long: only the Listener can make it sound again. The session is already saved. */
    private fun giveUp() {
        if (skips.isNavigating) {
            skips.onPlayRequestChanged(isRequested = false)
        }
        engine.pause()
        forget()
    }

    /**
     * Another app silenced the track that sounded or was about to: the session is saved as paused, because it may not
     * come back (RN-08). During a burst its destination is saved once known.
     */
    fun onInterrupted() {
        if (skips.isNavigating || !skips.closure.isOpen) {
            return
        }
        savePaused(skips.displayedPoint.index, skips.displayedPoint.positionMs)
        points.onInterrupted()
    }

    /** The other app finished. The device may have been asleep when the limit was reached. */
    fun onAudioReturned() {
        if (hasExceededLimit && engine.isPlayRequested) {
            giveUp()
        }
    }

    /** The Listener asks to play from where it is: that finishes the wait, whatever the system answers (RN-05). */
    fun onPlayOrdered() = forget()

    /** The Listener plays something else: the engine must be free to claim the audio, only once, when it is ready. */
    fun yieldToOrder() {
        forget()
        if (engine.isInterrupted) {
            engine.pause()
        }
    }

    /**
     * Saves the session as paused at [positionMs] of the track at [index], silenced or not allowed to start (RN-06).
     * The listening point has its own rules, which are up to [ListeningPointCoordinator].
     */
    fun savePaused(
        index: Int,
        positionMs: Long,
    ) {
        scope.launch { session.persistPause(positionMs, index, isListeningPoint = false) }
    }

    companion object {
        const val WAIT_LIMIT_MS = 120_000L
    }
}
