package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
import com.estebancoloradogonzalez.sonus.core.domain.model.SeekResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.lastHoldablePositionMs
import com.estebancoloradogonzalez.sonus.core.domain.model.resolveSeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Owns every seek within the current track (US-016, `TRG-PLAY-05`), whatever surface it comes from. Applies
 * the pure `resolveSeek` policy over the [SkipEngine] and persists the new position right away through
 * [SessionPersistenceCoordinator]. What follows the end of a track belongs to [TrackSkipCoordinator].
 * Confined to the main thread, like the engine.
 */
class TrackSeekCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
) {
    private var repositioned: Playthrough? = null
    private var heldAtEnd: Playthrough? = null

    private val current: Playthrough
        get() = Playthrough(skips.playthroughId, engine.currentIndex)

    /** The engine is refilling its buffer because of a seek, which is not preparing a new track. */
    val isRepositioning: Boolean
        get() = repositioned == current

    /** The Listener took the paused track to its end: it finishes once playback is resumed. */
    val isHeldAtEnd: Boolean
        get() =
            heldAtEnd == current &&
                !skips.isNavigating &&
                skips.closure.isOpen &&
                engine.currentPositionMs >= lastHoldablePositionMs(engine.durationMs)

    private val canSeek: Boolean
        get() =
            !skips.isNavigating &&
                skips.closure.isOpen &&
                engine.isSeekable &&
                engine.durationMs > 0 &&
                (engine.isReady || isRepositioning || isHeldAtEnd)

    /**
     * Moves to [positionMs]. A no-op when the track does not admit seeking now, or when [playthroughId] is
     * given and is no longer the current one: the order was meant for a track already left or restarted.
     */
    fun seek(
        positionMs: Long,
        playthroughId: Long? = null,
    ) {
        val isStale = playthroughId != null && playthroughId != skips.playthroughId
        if (isStale || !canSeek) {
            return
        }
        val durationMs = engine.durationMs
        heldAtEnd = null
        when (val resolution = resolveSeek(positionMs, durationMs, engine.isPlayRequested)) {
            is SeekResolution.Reposition -> {
                skips.protection.release()
                reposition(resolution.positionMs, savedPositionMs = resolution.positionMs, isAtEnd = false)
            }
            is SeekResolution.HoldAtEnd -> {
                heldAtEnd = current
                reposition(lastHoldablePositionMs(durationMs), savedPositionMs = durationMs, isAtEnd = true)
            }
            is SeekResolution.CompleteTrack -> skips.onTrackCompleted(engine.currentIndex)
        }
    }

    private fun reposition(
        positionMs: Long,
        savedPositionMs: Long,
        isAtEnd: Boolean,
    ) {
        val index = engine.currentIndex
        // Set before touching the engine: the event it raises publishes the state.
        repositioned = current
        engine.seekTo(positionMs)
        scope.launch { session.persistSeek(index, savedPositionMs, isAtEnd) }
    }

    /** The saved session was paused at the very end of the current track, and it is there again (US-030 RN-08). */
    fun onRestoredAtEnd() {
        heldAtEnd = current
    }

    /** The engine can play again from the position it was moved to. */
    fun onEngineReady() {
        repositioned = null
    }

    /** A track was removed from the queue: what is known about the others stays. */
    fun onRemoved(removal: QueueRemoval) {
        repositioned = repositioned?.relocatedBy(removal)
        heldAtEnd = heldAtEnd?.relocatedBy(removal)
    }

    /** A track was moved within the queue: what is known about all of them stays. */
    fun onMoved(move: QueueMove) {
        repositioned = repositioned?.relocatedBy(move)
        heldAtEnd = heldAtEnd?.relocatedBy(move)
    }

    /** Playback was resumed from any surface: a track held at its end finishes now. */
    fun onPlaybackResumed() {
        val finishes = isHeldAtEnd
        heldAtEnd = null
        if (finishes) {
            skips.onTrackCompleted(engine.currentIndex)
        }
    }
}
