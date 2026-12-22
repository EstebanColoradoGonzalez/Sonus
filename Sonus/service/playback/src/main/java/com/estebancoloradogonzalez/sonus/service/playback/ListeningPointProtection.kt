package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.PREVIOUS_RESTART_THRESHOLD_MS

/**
 * Decides when leaving a track must keep the listening point it already had: when it was restarted by
 * "previous" right before (US-015 RN-06) or has not started to sound yet (US-017 Scenario 8). Pausing or
 * seeking (US-016 RN-05) releases the former: both choose a new point.
 */
class ListeningPointProtection {
    private var restartedIndex: Int? = null
    private var sounded: Playthrough? = null

    fun protect(index: Int) {
        restartedIndex = index
    }

    fun release() {
        restartedIndex = null
    }

    /** Whether leaving the track at [cut] must keep the point it had before the restart. */
    fun covers(cut: TrackCut): Boolean = restartedIndex == cut.index && cut.positionMs <= PREVIOUS_RESTART_THRESHOLD_MS

    /** The Listener is hearing [playthrough]. */
    fun onSounding(playthrough: Playthrough) {
        sounded = playthrough
    }

    fun hasSounded(playthrough: Playthrough): Boolean = sounded == playthrough
}
