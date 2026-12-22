package com.estebancoloradogonzalez.sonus.service.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Calls [onTick] periodically while the track advances, so the surfaces show it live (US-016 Scenario 5). */
class PositionTicker(
    private val scope: CoroutineScope,
    private val onTick: () -> Unit,
) {
    private var ticking: Job? = null

    /** Starts or stops ticking; repeating the same value changes nothing. */
    fun setAdvancing(isAdvancing: Boolean) {
        when {
            !isAdvancing -> {
                ticking?.cancel()
                ticking = null
            }
            ticking == null -> ticking = scope.launch { tick() }
        }
    }

    private suspend fun tick() {
        while (true) {
            delay(INTERVAL_MS)
            onTick()
        }
    }

    companion object {
        const val INTERVAL_MS = 500L
    }
}
