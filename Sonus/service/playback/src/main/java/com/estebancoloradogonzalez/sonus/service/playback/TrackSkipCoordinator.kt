package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.nextIndexAfterEnd
import com.estebancoloradogonzalez.sonus.core.domain.model.nextIndexAfterFailure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Owns every change of track of the active session (US-015, [RF-07]/[RF-09]): skips requested by the
 * Listener from any surface, natural advance, repetition (US-018), failures and the end of the queue. Also
 * finds the track that plays when a stopped session is resumed (US-017). Applies the pure `resolveSkips` and
 * `resolveResume` policies over a [SkipEngine] and keeps the durable session pointing at the current track
 * through [SessionPersistenceCoordinator].
 *
 * During a burst nothing sounds: candidates are prepared in silence and only the final track starts.
 * Confined to the main thread, like the engine.
 */
class TrackSkipCoordinator(
    private val engine: SkipEngine,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
) {
    /** The burst in progress, if any. */
    internal var burst: SkipBurst? = null
        private set
    private var navigation: Job? = null

    /** How far the session has got in its queue. */
    val progress = QueueProgress()

    /** Whether leaving the current track keeps the listening point it already had. */
    val protection = ListeningPointProtection()

    /** Identifies the current run of a track: changes when the track changes or restarts, not on a seek. */
    val playthroughId: Long
        get() = progress.playthroughId

    /** Whether the session is stopped or its queue has ended. */
    val closure = SessionClosure()

    val isNavigating: Boolean
        get() = burst != null

    /** Positions an ended queue can go on with since a track was added (US-020 RN-06); empty otherwise. */
    val followingAfterEnd: List<Int>
        get() = if (closure.canContinue) engine.order.after(displayedPoint.index) else emptyList()

    /** What the surfaces must show: the original track until the burst settles, or where it was stopped. */
    val displayedPoint: PlaybackPoint
        get() =
            burst?.point
                ?: closure.stoppedAt
                ?: PlaybackPoint(engine.currentIndex, engine.currentPositionMs, engine.durationMs)

    /**
     * Applies one skip; a no-op without a queue, or forward once the queue has ended unless all of it repeats or a
     * track was added since (US-020 RN-06).
     */
    fun skip(direction: SkipDirection) {
        val active = burst
        val canLeaveEnd =
            direction == SkipDirection.PREVIOUS || engine.repeatMode == RepeatMode.ALL || closure.canContinue
        when {
            engine.itemCount == 0 -> Unit
            active != null -> active.add(direction)
            closure.isQueueEnded && !canLeaveEnd -> Unit
            else -> startBurst(direction)
        }
    }

    /** Starts a burst with [direction], or resumes the stopped session when it is `null`. */
    internal fun startBurst(direction: SkipDirection?) {
        val point = displayedPoint
        val origin = SkipOrigin(point.index, point.positionMs, closure.isQueueEnded, closure.canContinue)
        // The file may have disappeared since the session was closed, so it is checked again.
        val isReady = progress.lastReadyIndex == origin.index && closure.isOpen
        val cut =
            TrackCut(origin.index, origin.positionMs)
                .takeIf { isReady && !point.isAtEnd && !protection.covers(it) }
        val started = SkipBurst(origin, point, cut, isOriginPlayable = isReady, engine, scope)
        direction?.let(started::add)
        // Set before touching the engine: the event it raises publishes the navigating state.
        burst = started
        if (closure.isQueueEnded) {
            // The engine still holds its last track loaded: the check must open the file again.
            engine.stop()
        }
        engine.silence()
        navigation = scope.launch { navigate(started) }
    }

    private suspend fun navigate(active: SkipBurst) {
        var resolution: SkipResolution.Settled
        var startPositionMs: Long
        do {
            resolution = active.awaitResolution(session::knownPlayability)
            startPositionMs = session.persistDestination(resolution, active.origin, active.cut)
        } while (active.isOutdated)
        burst = null
        when (resolution) {
            is SkipResolution.Playable -> {
                val index = resolution.index
                val play = active.playWhenSettled
                if (resolution !is SkipResolution.ContinueTrack) {
                    progress.onStarted(index)
                    protection.release()
                }
                progress.onReady(index)
                if (resolution is SkipResolution.PlayTrack && resolution.fromStart && play) {
                    protection.protect(index)
                }
                closure.reopen()
                engine.start(index, startPositionMs, play)
                if (!play) {
                    session.persistPause(startPositionMs, index)
                }
            }
            is SkipResolution.EndQueue -> finishQueue(resolution.lastPlayableIndex, isSaved = true)
        }
    }

    /** Ends the queue at the start of the track at [index]. [isSaved] tells that the session already reflects it. */
    private fun finishQueue(
        index: Int,
        isSaved: Boolean,
    ) {
        progress.onStarted(index)
        protection.release()
        closure.endQueue()
        engine.finish(index)
        if (!isSaved) {
            scope.launch { session.persistStop(index, positionMs = 0L, cut = null) }
        }
    }

    /** Drops the burst in progress, if any, and returns the point it started from. */
    internal fun abandonBurst(): PlaybackPoint? {
        val abandoned = burst ?: return null
        navigation?.cancel()
        burst = null
        return abandoned.point
    }

    /** The track at [index] is prepared and can be played. It may be the same one, repeating (US-018 RN-06). */
    fun onTrackReady(index: Int) {
        val active = burst
        if (active != null) {
            active.completeCheck(index, isPlayable = true)
            return
        }
        if (closure.stoppedAt != null) {
            return
        }
        if (progress.onReady(index)) {
            protection.release()
            scope.launch { session.persistTrackEntered(index) }
        }
    }

    /**
     * The track at [index] failed. Continuity over correctness ([RF-09]): outside a burst the next track
     * takes over, and the queue only ends when there is none left to try (US-018 RN-05).
     */
    fun onTrackFailed(index: Int) {
        val active = burst
        when {
            active != null -> active.completeCheck(index, isPlayable = false)
            closure.isOpen -> {
                progress.onFailed(index)
                nextIndexAfterFailure(index, engine.order, engine.repeatMode, progress.failedIndexes)
                    ?.let(engine::cue)
                    ?: finishQueue(progress.lastReadyIndex ?: index, isSaved = false)
            }
        }
    }

    /**
     * The track at [index] reached its end and the engine did not go on by itself: the Listener took it there,
     * or nothing is left to play.
     */
    fun onTrackCompleted(index: Int) {
        val active = burst
        when {
            active != null -> active.completeCheck(index, isPlayable = true)
            closure.isOpen -> {
                progress.onFinished()
                nextIndexAfterEnd(index, engine.order, engine.repeatMode)
                    ?.let(engine::cue)
                    ?: finishQueue(index, isSaved = false)
            }
        }
    }

    /**
     * Playing or pausing was requested from any surface. During a burst it decides whether its destination
     * sounds. A pause takes over the protected listening point, unless the session is stopped.
     */
    fun onPlayRequestChanged(isRequested: Boolean) {
        burst?.playWhenSettled = isRequested
        if (!isRequested && (burst != null || closure.stoppedAt == null)) {
            protection.release()
        }
    }

    /**
     * A new queue replaces the active one, starting at [startIndex]. [savedRepeatMode] only applies to the first
     * one: from then on the engine holds the mode, which may be more recent than the saved one.
     */
    fun onSessionLoaded(
        startIndex: Int,
        savedRepeatMode: RepeatMode,
    ) {
        navigation?.cancel()
        burst = null
        if (engine.itemCount == 0) {
            engine.repeatMode = savedRepeatMode
        }
        progress.onLoaded(startIndex)
        protection.release()
        closure.reopen()
        engine.restoreSound()
    }
}
