package com.estebancoloradogonzalez.sonus.service.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Calls [onTick] every [intervalMs] while the track advances: the surfaces show it live (US-016 Scenario 5) and its
 * listening point is saved (US-024 RN-06).
 */
class PositionTicker(
    private val scope: CoroutineScope,
    private val intervalMs: Long = INTERVAL_MS,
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
            delay(intervalMs)
            onTick()
        }
    }

    companion object {
        const val INTERVAL_MS = 500L
    }
}
