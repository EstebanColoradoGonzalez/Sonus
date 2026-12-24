package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveResume
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveSkips
import com.estebancoloradogonzalez.sonus.core.domain.model.restorablePositionMs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One burst of consecutive skips (US-015 RN-05, contract §4.1), from the first tap until its destination
 * starts; without any skip, it resumes the session stopped at [point] (US-017 RN-04) or enters the track that takes
 * the place of a removed one (US-021 RN-05) or that starts at its listening point (US-024 RN-02), or takes up the saved
 * session again when it [isRestoring] (US-030). Accumulates the taps and finds out where they lead, checking in silence
 * the tracks whose playability is unknown. [cut] is the point where the original track was left, when it must be kept
 * as its listening point. [point] is what the surfaces show meanwhile.
 */
@Suppress("LongParameterList", "TooManyFunctions") // What it starts from, and one function per event that changes it.
internal class SkipBurst(
    origin: SkipOrigin,
    point: PlaybackPoint,
    cut: TrackCut?,
    isOriginPlayable: Boolean,
    private val engine: SkipEngine,
    private val scope: CoroutineScope,
    val isRestoring: Boolean = false,
) {
    var origin: SkipOrigin = origin
        private set

    var point: PlaybackPoint = point
        private set

    var cut: TrackCut? = cut
        private set

    private val skips = mutableListOf<SkipDirection>()
    private val checks = mutableMapOf<Int, Boolean>()
    private var resolvedSkips = 0
    private var resolvedMode: RepeatMode? = null
    private var resolvedOrder: QueueOrder? = null

    /** How many times a track was moved, which with shuffle off leaves the order of the positions as it was. */
    private var moves = 0
    private var resolvedMoves = 0
    private var quietWindow: Job? = null
    private var pendingCheck: PendingCheck? = null

    init {
        if (isOriginPlayable) {
            checks[origin.index] = true
        }
    }

    /** The burst replaces a track that failed and the Listener has not chosen another. */
    var followsFailure = false
        get() = field && skips.isEmpty()
        private set

    /** Some of its orders came from a screen, which must know if the system rejects them (US-027 RN-07). */
    var isFromScreen = false

    /** `false` when playback was paused after the last order of the burst. A restored session is not to sound. */
    var playWhenSettled = !isRestoring

    /** The saved point turned out not to be valid for the file, so it is not the one saved anymore (US-030 RN-08). */
    var isPointCorrected = false
        private set

    /** The restored track is at its very end and the Listener asks to play, which finishes it (US-030 RN-08). */
    val finishesRestoredTrack: Boolean
        get() = isRestoring && playWhenSettled && point.isAtEnd

    /**
     * Whether more taps arrived, or the repeat mode (US-018 RN-07) or the queue (US-019 RN-09, US-020 RN-07,
     * US-021 RN-09, US-022 RN-07) changed, after the last [awaitResolution].
     */
    val isOutdated: Boolean
        get() = skips.size > resolvedSkips || engine.repeatMode != resolvedMode || isQueueOutdated

    private val isQueueOutdated: Boolean
        get() = engine.order != resolvedOrder || moves != resolvedMoves

    /** The tracks at [failed] failed in a row right before, so they are not tried again (US-018 RN-05). */
    fun skipFailed(failed: Set<Int>) {
        checks += failed.associateWith { false }
        followsFailure = failed.isNotEmpty()
    }

    /** Every skip asks its destination to sound, even if playback was paused before it (US-015 RN-03, US-028 RN-05). */
    fun add(direction: SkipDirection) {
        skips += direction
        playWhenSettled = true
        quietWindow?.cancel()
        quietWindow = scope.launch { delay(BURST_WINDOW_MS) }
    }

    /** A track was added after the current one, which is the origin: the taps count over the enlarged queue. */
    fun onInserted(insertion: QueueInsertion) {
        val relocated = checks.mapKeys { (index, _) -> insertion.relocate(index) }
        checks.clear()
        checks.putAll(relocated)
        pendingCheck?.let { check -> check.index = check.index?.let(insertion::relocate) }
        origin =
            origin.copy(
                canContinue = origin.isQueueEnded,
                entryFallback = origin.entryFallback?.let(insertion::relocate),
            )
    }

    /**
     * A track other than the origin was removed: the taps count over the reduced queue. [canContinue] tells whether an
     * ended queue still has a track added later.
     */
    fun onRemoved(
        removal: QueueRemoval,
        canContinue: Boolean,
    ) {
        val relocated = checks.mapNotNull { (index, isPlayable) -> removal.relocate(index)?.to(isPlayable) }
        checks.clear()
        checks.putAll(relocated)
        pendingCheck?.let { check -> check.index = check.index?.let(removal::relocate) }
        val index = removal.relocate(origin.index) ?: origin.index
        origin =
            origin.copy(
                index = index,
                canContinue = canContinue,
                entryFallback = origin.entryFallback?.let { removal.relocate(it) ?: index },
            )
        point = point.copy(index = index)
        cut = cut?.copy(index = index)
    }

    /** A track was moved, maybe the origin: the taps count over the new order. An ended queue can go on after it. */
    fun onMoved(move: QueueMove) {
        moves++
        val relocated = checks.mapKeys { (index, _) -> move.relocate(index) }
        checks.clear()
        checks.putAll(relocated)
        pendingCheck?.let { check -> check.index = check.index?.let(move::relocate) }
        val index = move.relocate(origin.index)
        origin =
            origin.copy(
                index = index,
                canContinue = origin.isQueueEnded,
                entryFallback = origin.entryFallback?.let(move::relocate),
            )
        point = point.copy(index = index)
        cut = cut?.copy(index = index)
    }

    /** Stops waiting for a track that was removed while it was being checked; the engine must have lost it already. */
    fun releaseRemovedCheck() {
        pendingCheck?.takeIf { it.index == null }?.isPlayable?.complete(false)
    }

    /**
     * Destination of the burst, once no tap has arrived for [BURST_WINDOW_MS]. [readKnown] gives what the
     * catalog says about each queue position; the checks made by this burst prevail over it.
     */
    suspend fun awaitResolution(readKnown: suspend () -> List<Boolean?>): SkipResolution.Settled {
        while (true) {
            val repeatMode = engine.repeatMode
            val order = engine.order
            resolvedSkips = skips.size
            resolvedMode = repeatMode
            resolvedOrder = order
            resolvedMoves = moves
            val known = readKnown()
            if (isQueueOutdated) {
                continue
            }
            val playability = List(order.positions.size) { checks[it] ?: known.getOrNull(it) }
            when (val resolution = resolve(playability, repeatMode, order)) {
                is SkipResolution.NeedsCheck -> check(resolution.index)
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
    ): SkipResolution {
        val fallback = origin.entryFallback
        return when {
            skips.isNotEmpty() -> resolveSkips(origin, skips, playability, repeatMode, order)
            fallback != null -> resolveEntry(origin.index, fallback, playability, repeatMode, order)
            else -> {
                val isAtEnd = if (isRestoring) finishesRestoredTrack else point.isAtEnd
                resolveResume(origin.index, isAtEnd, playability, repeatMode, order)
            }
        }
    }

    private suspend fun check(index: Int) {
        val check = PendingCheck(index)
        pendingCheck = check
        engine.cue(index)
        val isPlayable = check.isPlayable.await()
        // Read after waiting: a track added, removed or moved meanwhile may have moved it.
        check.index?.let { checks[it] = isPlayable }
        if (isRestoring && isPlayable && check.index == origin.index) {
            confirmPoint()
        }
    }

    /** The restored track is prepared, so what its file allows is known. */
    private fun confirmPoint() {
        val positionMs = restorablePositionMs(point.positionMs, engine.durationMs, engine.isSeekable)
        isPointCorrected = isPointCorrected || positionMs != point.positionMs
        point = point.copy(positionMs = positionMs, durationMs = engine.durationMs)
        origin = origin.copy(positionMs = positionMs)
    }

    /** Reports what the engine found out about [index]; ignored unless that track is being checked. */
    fun completeCheck(
        index: Int,
        isPlayable: Boolean,
    ) {
        pendingCheck?.takeIf { it.index == index }?.isPlayable?.complete(isPlayable)
    }

    private class PendingCheck(var index: Int?) {
        val isPlayable = CompletableDeferred<Boolean>()
    }

    companion object {
        const val BURST_WINDOW_MS = 300L
    }
}
