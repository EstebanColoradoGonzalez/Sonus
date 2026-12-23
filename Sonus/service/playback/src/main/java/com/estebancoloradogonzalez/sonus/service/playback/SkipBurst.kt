package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveResume
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveSkips
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One burst of consecutive skips (US-015 RN-05, contract §4.1), from the first tap until its destination
 * starts; without any skip, it resumes the session stopped at [point] (US-017 RN-04). Accumulates the taps and
 * finds out where they lead, checking in silence the tracks whose playability is unknown. [cut] is the point
 * where the original track was left, when it must be kept as its listening point. [point] is what the surfaces
 * show meanwhile.
 */
internal class SkipBurst(
    val origin: SkipOrigin,
    val point: PlaybackPoint,
    val cut: TrackCut?,
    isOriginPlayable: Boolean,
    private val engine: SkipEngine,
    private val scope: CoroutineScope,
) {
    private val skips = mutableListOf<SkipDirection>()
    private val checks = mutableMapOf<Int, Boolean>()
    private var resolvedSkips = 0
    private var resolvedMode: RepeatMode? = null
    private var resolvedOrder: QueueOrder? = null
    private var quietWindow: Job? = null
    private var pendingCheck: PendingCheck? = null

    init {
        if (isOriginPlayable) {
            checks[origin.index] = true
        }
    }

    /** `false` when playback was paused while the burst was in progress. */
    var playWhenSettled = true

    /**
     * Whether more taps arrived, or the repeat mode (US-018 RN-07) or the order of the queue (US-019 RN-09) changed,
     * after the last [awaitResolution].
     */
    val isOutdated: Boolean
        get() = skips.size > resolvedSkips || engine.repeatMode != resolvedMode || engine.order != resolvedOrder

    fun add(direction: SkipDirection) {
        skips += direction
        quietWindow?.cancel()
        quietWindow = scope.launch { delay(BURST_WINDOW_MS) }
    }

    /**
     * Destination of the burst, once no tap has arrived for [BURST_WINDOW_MS]. [known] is what the catalog
     * says about each queue position; the checks made by this burst prevail over it.
     */
    suspend fun awaitResolution(known: List<Boolean?>): SkipResolution.Settled {
        while (true) {
            val repeatMode = engine.repeatMode
            val order = engine.order
            resolvedSkips = skips.size
            resolvedMode = repeatMode
            resolvedOrder = order
            val playability = known.mapIndexed { index, isPlayable -> checks[index] ?: isPlayable }
            when (val resolution = resolve(playability, repeatMode, order)) {
                is SkipResolution.NeedsCheck -> checks[resolution.index] = check(resolution.index)
                is SkipResolution.Settled -> {
                    quietWindow?.join()
                    if (!isOutdated) {
                        return resolution
                    }
                }
            }
        }
    }

    private fun resolve(
        playability: List<Boolean?>,
        repeatMode: RepeatMode,
        order: QueueOrder,
    ): SkipResolution =
        if (skips.isEmpty()) {
            resolveResume(origin.index, point.isAtEnd, playability, repeatMode, order)
        } else {
            resolveSkips(origin, skips, playability, repeatMode, order)
        }

    private suspend fun check(index: Int): Boolean {
        val check = PendingCheck(index)
        pendingCheck = check
        engine.cue(index)
        return check.isPlayable.await()
    }

    /** Reports what the engine found out about [index]; ignored unless that track is being checked. */
    fun completeCheck(
        index: Int,
        isPlayable: Boolean,
    ) {
        pendingCheck?.takeIf { it.index == index }?.isPlayable?.complete(isPlayable)
    }

    private class PendingCheck(val index: Int) {
        val isPlayable = CompletableDeferred<Boolean>()
    }

    companion object {
        const val BURST_WINDOW_MS = 300L
    }
}
