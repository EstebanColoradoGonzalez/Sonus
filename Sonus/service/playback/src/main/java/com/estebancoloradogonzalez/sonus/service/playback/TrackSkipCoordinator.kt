package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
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
 * through [SessionPersistenceCoordinator]. [TrackRemovalCoordinator] relies on it to leave a track that is about to be
 * removed (US-021).
 *
 * During a burst nothing sounds: candidates are prepared in silence and only the final track starts.
 * Confined to the main thread, like the engine.
 */
@Suppress("TooManyFunctions") // Every change of track goes through here; the set grows story by story.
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

    /** Positions an ended queue can go on with since a track was added (US-020) or moved (US-022 RN-06), if any. */
    val followingAfterEnd: List<Int>
        get() = if (closure.canContinue) engine.order.after(displayedPoint.index) else emptyList()

    /** What the surfaces must show: the original track until the burst settles, or where it was stopped. */
    val displayedPoint: PlaybackPoint
        get() =
            burst?.point
                ?: closure.stoppedAt
                ?: PlaybackPoint(engine.currentIndex, engine.currentPositionMs, engine.durationMs)

    /** Where the current track is left, or `null` when it must keep the listening point it had. */
    internal val currentCut: TrackCut?
        get() = burst.let { if (it != null) it.cut else cutAt(displayedPoint) }

    private fun cutAt(point: PlaybackPoint): TrackCut? =
        TrackCut(point.index, point.positionMs).takeIf {
            isKnownPlayable(point.index) && !point.isAtEnd && !protection.covers(it)
        }

    /** The file may disappear once the session is closed, so then it is checked again. */
    private fun isKnownPlayable(index: Int): Boolean = progress.lastReadyIndex == index && closure.isOpen

    /**
     * Applies one skip; a no-op without a queue, or forward once the queue has ended unless all of it repeats or a
     * track was added (US-020 RN-06) or moved (US-022 RN-06) since. Closes the session when the queue was emptied
     * (US-021 RN-11).
     */
    fun skip(direction: SkipDirection) {
        val active = burst
        val canLeaveEnd =
            direction == SkipDirection.PREVIOUS || engine.repeatMode == RepeatMode.ALL || closure.canContinue
        when {
            engine.itemCount == 0 -> Unit
            closure.isQueueEmptied -> closeSession()
            active != null -> active.add(direction)
            closure.isQueueEnded && !canLeaveEnd -> Unit
            else -> startBurst(direction)
        }
    }

    /** Starts a burst with [direction], or resumes the stopped session when it is `null`. */
    internal fun startBurst(direction: SkipDirection?) {
        val point = displayedPoint
        val origin = SkipOrigin(point.index, point.positionMs, closure.isQueueEnded, closure.canContinue)
        val started = SkipBurst(origin, point, cutAt(point), isKnownPlayable(origin.index), engine, scope)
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

    /**
     * Leaves the current track, about to be removed, for the one at [origin], which takes its place playing or paused
     * like it was (US-021 RN-05). Pending taps are dropped. It is prepared in silence until [launchEntry].
     */
    internal fun prepareEntry(origin: SkipOrigin) {
        val play = burst?.playWhenSettled ?: engine.isPlayRequested
        abandonBurst()
        val point = PlaybackPoint(origin.index, origin.positionMs, durationMs = 0L)
        // Set before touching the engine: the event it raises publishes the navigating state.
        burst = SkipBurst(origin, point, cut = null, isOriginPlayable = false, engine, scope)
        burst?.playWhenSettled = play
        closure.reopen()
        engine.silence()
        engine.cue(origin.index)
    }

    /** Starts the track of [prepareEntry], or the next one that can be played, once the queue is reduced. */
    internal fun launchEntry() {
        burst?.let { entry -> navigation = scope.launch { navigate(entry) } }
    }

    /** Leaves the current track, about to be removed, for the start of the one at [index], with the queue ended. */
    internal fun endQueueAt(index: Int) {
        abandonBurst()
        finishQueue(index, isSaved = false)
    }

    /** Leaves the current track of a closed session, about to be removed, stopping it at [point] of another one. */
    internal fun stopAt(point: PlaybackPoint) {
        progress.onStarted(point.index)
        protection.release()
        closure.stop(point)
        engine.stop()
    }

    /** A track other than the current one is removed: every position keeps referring to the same track. */
    internal fun onRemoved(removal: QueueRemoval) {
        progress.onRemoved(removal)
        protection.onRemoved(removal)
        closure.stoppedAt?.let { point -> removal.relocate(point.index)?.let(closure::relocateStop) }
        burst?.onRemoved(removal, closure.canContinue)
    }

    /** A track is moved, maybe the current one: every position keeps referring to the same track (US-022 RN-01). */
    internal fun onMoved(move: QueueMove) {
        progress.onMoved(move)
        protection.onMoved(move)
        closure.stoppedAt?.let { point -> closure.relocateStop(move.relocate(point.index)) }
        closure.onReordered()
        burst?.onMoved(move)
    }

    /** Only the current track is left, already out of the library: it goes on until it is left (US-021 RN-11). */
    internal fun onQueueEmptied() {
        closure.onQueueEmptied()
        engine.endsWithCurrent = true
    }

    /** Leaves no session, since its queue has no tracks (US-021 RN-08). */
    internal fun closeSession() {
        abandonBurst()
        protection.release()
        closure.reopen()
        session.forgetQueue()
        engine.clear()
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
            closure.isQueueEmptied -> closeSession()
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
            closure.isQueueEmptied -> closeSession()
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
        engine.endsWithCurrent = false
        engine.restoreSound()
    }
}
