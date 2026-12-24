package com.estebancoloradogonzalez.sonus.service.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Saves the listening point of the current `PODCAST` when it is not the Listener who leaves it (US-024): periodically
 * while it sounds, when the system silences it and when another queue is about to replace its own. Where it is left and
 * whether that point counts is up to [TrackSkipCoordinator.currentCut]. The periodic save also covers the session, for
 * any type of track, because the system may close the app at any time (US-030 RN-01). Confined to the main thread, like
 * the engine.
 */
class ListeningPointCoordinator(
    private val skips: TrackSkipCoordinator,
    private val loadedQueue: LoadedQueue,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
) {
    private val ticker = PositionTicker(scope, SAVE_INTERVAL_MS, ::savePeriodically)
    private var timedPlaythroughId: Long? = null

    /** Keeps the engine aware of which tracks start at a listening point. */
    fun followSaved() {
        scope.launch { loadedQueue.followListeningPoints(onChanged = skips::updateEnd) }
    }

    /**
     * Reports whether the current track is sounding; repeating it changes nothing. The interval starts again when the
     * track starts, restarts or is resumed (RN-06), so it never ends while a restart is protected (Scenario 9).
     */
    fun onSoundingChanged(isSounding: Boolean) {
        if (timedPlaythroughId != skips.playthroughId) {
            timedPlaythroughId = skips.playthroughId
            ticker.setAdvancing(false)
        }
        ticker.setAdvancing(isSounding)
    }

    /** The system silenced the current track (Scenario 8). A restart stays protected: it may go on sounding. */
    fun onInterrupted() {
        // During a burst the track was already left, and the burst saves it.
        if (!skips.isNavigating) {
            launchSave()
        }
    }

    /** Saves where the current track, or the one the pending skips started from, is left (RN-03). */
    suspend fun save() = session.persistListeningPoint(skips.currentCut)

    private fun savePeriodically() {
        if (!skips.isNavigating) {
            // Read before launching: the write belongs to this very moment.
            val point = skips.displayedPoint
            val cut = skips.currentCut
            scope.launch { session.persistPosition(point.index, point.positionMs, cut) }
            skips.protection.release()
        }
    }

    private fun launchSave() {
        // Read before launching: the write belongs to this very moment.
        val cut = skips.currentCut
        scope.launch { session.persistListeningPoint(cut) }
    }

    companion object {
        const val SAVE_INTERVAL_MS = 10_000L
    }
}
