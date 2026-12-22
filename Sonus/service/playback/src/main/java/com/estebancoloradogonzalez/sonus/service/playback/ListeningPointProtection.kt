package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.PREVIOUS_RESTART_THRESHOLD_MS

/**
 * Remembers the track restarted by "previous", whose earlier listening point must survive being left right
 * after (US-015 RN-06). Pausing or seeking (US-016 RN-05) releases it: both choose a new point.
 */
class ListeningPointProtection {
    private var restartedIndex: Int? = null

    fun protect(index: Int) {
        restartedIndex = index
    }

    fun release() {
        restartedIndex = null
    }

    /** Whether leaving the track at [cut] must keep the point it had before the restart. */
    fun covers(cut: TrackCut): Boolean = restartedIndex == cut.index && cut.positionMs <= PREVIOUS_RESTART_THRESHOLD_MS
}
