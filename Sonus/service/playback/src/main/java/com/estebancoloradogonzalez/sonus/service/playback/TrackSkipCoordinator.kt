package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.isUsableStart
import com.estebancoloradogonzalez.sonus.core.domain.model.lastHoldablePositionMs
import com.estebancoloradogonzalez.sonus.core.domain.model.nextIndexAfterEnd
import com.estebancoloradogonzalez.sonus.core.domain.model.nextIndexAfterFailure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Owns every change of track of the active session (US-015, [RF-07]/[RF-09]): skips requested by the
 * Listener from any surface, natural advance, repetition (US-018), failures and the end of the queue. Also
 * finds the track that plays when a stopped session is resumed (US-017), and where a `PODCAST` starts whatever leads to
 * it (US-024 RN-02). Applies the pure `resolveSkips` and
 * `resolveResume` policies over a [SkipEngine] and keeps the durable session pointing at the current track
 * through [SessionPersistenceCoordinator]. [TrackRemovalCoordinator] relies on it to leave a track that is about to be
 * removed (US-021).
 *
 * During a burst nothing sounds: candidates are prepared in silence and only the final track starts.
 * Confined to the main thread, like the engine.
 *
 * [onOrderRejected] is told when the system does not let the destination of a burst sound, if a screen asked for it
 * (US-027 RN-07). [failures] marks the tracks that fail and tells the Listener about them (US-029).
 */
@Suppress("TooManyFunctions") // Every change of track goes through here; the set grows story by story.
class TrackSkipCoordinator(
    private val engine: SkipEngine,
    private val loadedQueue: LoadedQueue,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
    val failures: TrackFailureCoordinator,
    private val onOrderRejected: () -> Unit = {},
) {
    /** The burst in progress, if any. */
    internal var burst: SkipBurst? = null
        private set
    private var navigation: Job? = null

    /** A start past the beginning still to be confirmed with the file, or `null` when the current run has none. */
    private var unconfirmedStart: UnconfirmedStart? = null
        get() = field?.takeIf { it.playthroughId == playthroughId }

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

    /** The saved session is being taken up again, its file still to be checked (US-030). */
    val isRestoring: Boolean
        get() = burst?.isRestoring == true

    /** Whether a track sounds or is about to, also while the system silences it for a moment (US-025 Scenario 9). */
    val isPlaybackExpected: Boolean
        get() = burst?.playWhenSettled ?: (closure.isOpen && engine.isPlayRequested)

    /**
     * Whether what follows the last track is still being prepared, so the surfaces must keep showing that one: if it
     * cannot be played, it must never be seen (US-025 Scenario 4).
     */
    val isBetweenTracks: Boolean
        get() = progress.isBetweenRuns && closure.isOpen && engine.itemCount > 0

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
            isKnownPlayable(point.index) && engine.isSeekable && !point.isAtEnd && !protection.covers(it)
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
            active != null -> {
                yieldToOrder()
                active.add(direction)
            }
            closure.isQueueEnded && !canLeaveEnd -> Unit
            else -> startBurst(direction)
        }
    }

    /**
     * The Listener asks to play while another app keeps the engine silent. The audio is claimed only once, when the
     * destination is known: it may be the end of the queue (US-027 RN-06). An interruption that comes later finds the
     * engine still playing, so the destination waits for it.
     */
    private fun yieldToOrder() {
        if (engine.isInterrupted) {
            engine.pause()
        }
    }

    /** The order that has just been given, if it is still in progress, came from a screen. */
    fun onScreenOrder() {
        burst?.isFromScreen = true
    }

    /** Starts a burst with [direction], or resumes the stopped session when it is `null`. */
    internal fun startBurst(direction: SkipDirection?) {
        val point = displayedPoint
        val origin = SkipOrigin(point.index, point.positionMs, closure.isQueueEnded, closure.canContinue)
        val started = SkipBurst(origin, point, cutAt(point), isKnownPlayable(origin.index), engine, scope)
        direction?.let(started::add)
        // Set before touching the engine: the event it raises publishes the navigating state.
        burst = started
        if (!closure.isOpen) {
            // The system may close the app before the track is ready (US-030 RN-03).
            scope.launch { session.persistOpened() }
        }
        yieldToOrder()
        if (closure.isQueueEnded) {
            // The engine still holds its last track loaded: the check must open the file again.
            engine.stop()
        }
        engine.silence()
        navigation = scope.launch { navigate(started) }
    }

    /**
     * Takes up the saved session again at [point] of the queue just loaded, paused unless the Listener asks to play
     * meanwhile. Its file is checked in silence, and if it cannot be played the next one takes over (US-030 RN-07).
     * [onHeldAtEnd] is told when it is left at the very end of the track.
     */
    internal fun restore(
        point: PlaybackPoint,
        onHeldAtEnd: () -> Unit,
    ) {
        val origin = SkipOrigin(point.index, point.positionMs)
        val restored =
            SkipBurst(origin, point, cut = null, isOriginPlayable = false, engine, scope, isRestoring = true)
        // Set before touching the engine: the event it raises publishes the state.
        burst = restored
        engine.silence()
        navigation = scope.launch { navigate(restored, onHeldAtEnd) }
    }

    /** Leaves the queue just loaded stopped at [point], as it was saved; its file is checked once resumed (RN-07). */
    internal fun restoreStopped(point: PlaybackPoint) = closure.stop(point)

    /**
     * Leaves the current track, about to be removed, for the one at [origin], which takes its place playing or paused
     * like it was (US-021 RN-05). Pending taps are dropped. It is prepared in silence until [launchEntry].
     */
    internal fun prepareEntry(origin: SkipOrigin) {
        val play = burst?.playWhenSettled ?: engine.isPlayRequested
        abandonBurst()
        closure.reopen()
        cueEntry(origin, play)
    }

    private fun cueEntry(
        origin: SkipOrigin,
        play: Boolean,
    ) {
        val point = PlaybackPoint(origin.index, origin.positionMs, durationMs = 0L)
        val entry = SkipBurst(origin, point, cut = null, isOriginPlayable = false, engine, scope)
        entry.playWhenSettled = play
        // Set before touching the engine: the event it raises publishes the navigating state.
        burst = entry
        engine.silence()
        engine.cue(origin.index)
    }

    /**
     * Goes on to the track at [index] once the current one ended or failed. A `PODCAST` with a listening point is
     * prepared in silence, so its beginning is never heard (US-024 Scenario 3).
     */
    private fun goOnAt(
        index: Int,
        play: Boolean,
    ) {
        val listeningPointMs = loadedQueue.listeningPointAt(index)
        if (listeningPointMs == null) {
            engine.cue(index)
        } else {
            cueEntry(SkipOrigin(index, listeningPointMs, entryFallback = progress.lastReadyIndex ?: index), play)
            burst?.skipFailed(progress.failedIndexes)
        }
        if (play) {
            // The engine may have paused by itself at the end of the previous track.
            engine.play()
        }
        if (listeningPointMs != null) {
            launchEntry()
        }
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
        updateEnd()
    }

    /**
     * Decides whether the engine may go on by itself after the current track, without a gap. It must not when the queue
     * was emptied, when what follows is marked as not playable (US-029 RN-05) or starts at its listening point (US-024
     * RN-02), or while the current start is unconfirmed, because a file shorter than it would end right away (US-024
     * RN-09). To be called after any change.
     */
    fun updateEnd() {
        engine.endsWithCurrent = closure.isQueueEmptied || unconfirmedStart != null || isFollowedByStop()
    }

    /** Keeps the engine aware of which tracks are marked as not playable. */
    fun followAvailability() {
        scope.launch { loadedQueue.followAvailability(onChanged = ::updateEnd) }
    }

    /** The track that the engine would go on with by itself cannot be played, or not from its beginning. */
    private fun isFollowedByStop(): Boolean {
        val index = engine.currentIndex
        val hasTracks = engine.itemCount > 0
        val next = if (hasTracks) nextIndexAfterEnd(index, engine.order, engine.repeatMode) else null
        if (next == null || next == index) {
            return false
        }
        // The same track has no listening point anymore once it ends.
        val isAnotherTrack = loadedQueue.trackIdAt(next) != loadedQueue.trackIdAt(index)
        return next in loadedQueue.unplayableIndexes || isAnotherTrack && loadedQueue.listeningPointAt(next) != null
    }

    /** The track at [index] was heard to its end, so it starts from the beginning next time (US-024 RN-05). */
    internal fun forgetListeningPoint(index: Int) {
        val trackId = loadedQueue.trackIdAt(index) ?: return
        loadedQueue.forgetListeningPoint(trackId)
        scope.launch { session.clearListeningPoint(trackId) }
    }

    /**
     * Whether the track at [index], now prepared, can start at its listening point. Otherwise it starts again from the
     * beginning (US-024 RN-09/RN-13), playing or paused according to [play].
     */
    private fun confirmStart(
        index: Int,
        play: Boolean,
    ): Boolean {
        val start = unconfirmedStart ?: return true
        unconfirmedStart = null
        val isUsable = isUsableStart(start.positionMs, engine.durationMs, engine.isSeekable)
        if (!isUsable) {
            engine.start(index, positionMs = 0L, play)
            scope.launch { session.persistTrackEntered(index) }
        }
        return isUsable
    }

    /** Leaves no session, since its queue has no tracks (US-021 RN-08). */
    internal fun closeSession() {
        abandonBurst()
        failures.abandon()
        protection.release()
        closure.reopen()
        closure.withdrawControls()
        session.forgetQueue()
        engine.clear()
    }

    private suspend fun navigate(
        active: SkipBurst,
        onHeldAtEnd: () -> Unit = {},
    ) {
        var resolution: SkipResolution.Settled
        var startPositionMs: Long
        do {
            resolution = active.awaitResolution(session::knownPlayability)
            if (active.finishesRestoredTrack) {
                forgetListeningPoint(active.origin.index)
            }
            startPositionMs = session.persistDestination(resolution, active.origin, active.cut)
        } while (active.isOutdated)
        burst = null
        when (resolution) {
            is SkipResolution.Playable ->
                if (active.isRestoring && !active.playWhenSettled) {
                    settleRestored(active, resolution, startPositionMs, onHeldAtEnd)
                } else {
                    settle(active, resolution, startPositionMs)
                }
            is SkipResolution.EndQueue -> finishQueue(resolution.lastPlayableIndex, isSaved = true)
        }
    }

    /** The saved session is ready, paused. What was saved only changes if it was not valid (US-030 RN-04). */
    private suspend fun settleRestored(
        restored: SkipBurst,
        resolution: SkipResolution.Playable,
        startPositionMs: Long,
        onHeldAtEnd: () -> Unit,
    ) {
        val index = resolution.index
        val isSameTrack = resolution is SkipResolution.ContinueTrack
        if (!isSameTrack) {
            progress.onStarted(index, restored.followsFailure)
        }
        val isHeldAtEnd = isSameTrack && restored.point.isAtEnd
        // The end is not a start to confirm: it is where the track must stay.
        expectStart(if (isHeldAtEnd) 0L else startPositionMs)
        progress.onReady(index)
        if (isHeldAtEnd) {
            engine.start(index, lastHoldablePositionMs(restored.point.durationMs), play = false)
            onHeldAtEnd()
        } else {
            engine.start(index, startPositionMs, play = false)
        }
        if (isSameTrack && restored.isPointCorrected) {
            session.persistPause(startPositionMs, index, isListeningPoint = false)
        }
        failures.onTrackPlayable()
    }

    private suspend fun settle(
        active: SkipBurst,
        resolution: SkipResolution.Playable,
        startPositionMs: Long,
    ) {
        val index = resolution.index
        val play = active.playWhenSettled
        if (resolution !is SkipResolution.ContinueTrack) {
            progress.onStarted(index, active.followsFailure)
            protection.release()
        }
        expectStart(startPositionMs)
        progress.onReady(index)
        if (resolution is SkipResolution.PlayTrack && resolution.fromStart && play) {
            protection.protect(index)
        }
        closure.reopen()
        // Only a pause of the Listener chooses a new listening point.
        val isListeningPoint = engine.isSeekable && !play
        engine.start(index, startPositionMs, play)
        if (play) {
            onStartRequested(active)
        }
        if (!engine.isPlayRequested || engine.isInterrupted) {
            session.persistPause(startPositionMs, index, isListeningPoint)
        }
        failures.onTrackPlayable()
    }

    /** The destination of [settled] was asked to play, which the system may have rejected. */
    private fun onStartRequested(settled: SkipBurst) {
        when {
            engine.isPlayRequested -> closure.showControls()
            settled.isFromScreen -> {
                failures.onOrderRejected()
                onOrderRejected()
            }
        }
    }

    /** The current run starts, or goes on once stopped, at [positionMs]. */
    private fun expectStart(positionMs: Long) {
        unconfirmedStart = UnconfirmedStart(playthroughId, positionMs).takeIf { positionMs > 0 }
        updateEnd()
    }

    /**
     * Ends the queue at the start of the track at [index]. [isSaved] tells that the session already reflects it. When
     * no track could be played, the engine does not try the last one again (US-025 Scenario 10).
     */
    private fun finishQueue(
        index: Int,
        isSaved: Boolean,
    ) {
        progress.onStarted(index)
        protection.release()
        closure.endQueue()
        failures.onQueueEnded(progress.hasPlayed)
        if (!progress.hasPlayed) {
            closure.withdrawControls()
        }
        engine.finish(index, isPrepared = progress.hasPlayed)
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
        if (engine.isPlayRequested) {
            closure.showControls()
        }
        confirmStart(index, engine.isPlayRequested)
        failures.onTrackPlayable()
    }

    /** The current track reached its end and the engine went on by itself, to another one or repeating it. */
    fun onTrackPassed() {
        progress.registeredIndex?.let(::forgetListeningPoint)
        progress.onFinished()
    }

    /**
     * The track at [index] failed. Continuity over correctness ([RF-09]): outside a burst the next track
     * takes over, and the queue only ends when there is none left to try (US-018 RN-05). [isDamaged] tells that its
     * file was read but cannot be decoded (US-029 RN-03).
     */
    fun onTrackFailed(
        index: Int,
        isDamaged: Boolean,
    ) {
        val active = burst
        if (active != null || closure.isOpen) {
            failures.onFailed(index, isDamaged)
        }
        if (engine.isInterrupted) {
            // Preparing another track would take the audio away from the other app: the wait finishes (US-027 RN-01).
            active?.playWhenSettled = false
            engine.pause()
        }
        when {
            active != null -> active.completeCheck(index, isPlayable = false)
            closure.isQueueEmptied -> closeSession()
            closure.isOpen -> {
                progress.onFailed(index)
                val excluded = progress.failedIndexes + loadedQueue.unplayableIndexes
                nextIndexAfterFailure(index, engine.order, engine.repeatMode, excluded)
                    ?.let { goOnAt(it, engine.isPlayRequested) }
                    ?: finishQueue(progress.lastReadyIndex ?: index, isSaved = false)
            }
        }
    }

    /**
     * The track at [index] reached its end and the engine did not go on by itself: the Listener took it there, it was
     * told not to (see [updateEnd]) or nothing is left to play.
     */
    fun onTrackCompleted(index: Int) {
        val active = burst
        when {
            active != null -> active.completeCheck(index, isPlayable = true)
            closure.isQueueEmptied -> closeSession()
            closure.isOpen && confirmStart(index, play = true) -> {
                forgetListeningPoint(index)
                progress.onFinished()
                nextIndexAfterEnd(index, engine.order, engine.repeatMode, loadedQueue.unplayableIndexes)
                    ?.let { goOnAt(it, play = true) }
                    ?: finishQueue(index, isSaved = false)
            }
        }
    }

    /**
     * Playing or pausing was requested from any surface. During a burst it decides whether its destination
     * sounds. A pause takes over the protected listening point, unless the session is stopped. The controls of a new
     * queue wait for its first track, which may end up paused before it is ready (US-028 RN-08).
     */
    fun onPlayRequestChanged(isRequested: Boolean) {
        burst?.playWhenSettled = isRequested
        val isTrackLoaded = burst == null && closure.isOpen && progress.hasPlayed
        if (isRequested && isTrackLoaded) {
            closure.showControls()
        }
        if (!isRequested && (burst != null || closure.stoppedAt == null)) {
            protection.release()
        }
    }

    /**
     * A new queue replaces the active one, starting at [startPositionMs] of the track at [startIndex].
     * [savedRepeatMode] only applies to the first one: from then on the engine holds the mode, which may be more recent
     * than the saved one.
     */
    fun onSessionLoaded(
        startIndex: Int,
        savedRepeatMode: RepeatMode,
        startPositionMs: Long = 0L,
    ) {
        navigation?.cancel()
        burst = null
        failures.onQueueLoaded()
        if (engine.itemCount == 0) {
            engine.repeatMode = savedRepeatMode
        }
        progress.onLoaded(startIndex)
        protection.release()
        closure.reopen()
        expectStart(startPositionMs)
        engine.restoreSound()
    }

    /** The run [playthroughId] starts at [positionMs]. */
    private data class UnconfirmedStart(
        val playthroughId: Long,
        val positionMs: Long,
    )
}
