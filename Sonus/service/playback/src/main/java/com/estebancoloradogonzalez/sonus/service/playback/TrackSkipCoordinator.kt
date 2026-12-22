package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Owns every change of track of the active session (US-015, [RF-07]/[RF-09]): skips requested by the
 * Listener from any surface, natural advance, failures and the end of the queue. Also finds the track that
 * plays when a stopped session is resumed (US-017). Applies the pure `resolveSkips` and `resolveResume`
 * policies over a [SkipEngine] and keeps the durable session pointing at the current track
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
    private var burst: SkipBurst? = null
    private var navigation: Job? = null

    /** Queue position the durable session points at. */
    private var registeredIndex = 0

    /** Last queue position that proved to be playable. */
    private var lastReadyIndex: Int? = null

    /** Whether leaving the current track keeps the listening point it already had. */
    val protection = ListeningPointProtection()

    /** Identifies the current run of a track: changes when the track changes or restarts, not on a seek. */
    var playthroughId = 0L
        private set

    /** Whether the session is stopped or its queue has ended. */
    val closure = SessionClosure()

    val isNavigating: Boolean
        get() = burst != null

    /** What the surfaces must show: the original track until the burst settles, or where it was stopped. */
    val displayedPoint: PlaybackPoint
        get() =
            burst?.point
                ?: closure.stoppedAt
                ?: PlaybackPoint(engine.currentIndex, engine.currentPositionMs, engine.durationMs)

    /** Applies one skip; a no-op without a queue, or forward once the queue has ended. */
    fun skip(direction: SkipDirection) {
        val active = burst
        when {
            engine.itemCount == 0 -> Unit
            active != null -> active.add(direction)
            closure.isQueueEnded && direction == SkipDirection.NEXT -> Unit
            else -> startBurst(direction)
        }
    }

    /** Starts a burst with [direction], or resumes the stopped session when it is `null`. */
    internal fun startBurst(direction: SkipDirection?) {
        val point = displayedPoint
        val origin = SkipOrigin(point.index, point.positionMs, closure.isQueueEnded)
        // The file may have disappeared since the session was stopped, so it is checked again.
        val isReady = lastReadyIndex == origin.index && closure.stoppedAt == null
        val cut =
            TrackCut(origin.index, origin.positionMs)
                .takeIf { isReady && closure.isOpen && !point.isAtEnd && !protection.covers(it) }
        val started = SkipBurst(origin, point, cut, isOriginPlayable = isReady, engine, scope)
        direction?.let(started::add)
        // Set before touching the engine: the event it raises publishes the navigating state.
        burst = started
        engine.silence()
        navigation = scope.launch { navigate(started) }
    }

    private suspend fun navigate(active: SkipBurst) {
        val known = session.knownPlayability()
        val playability = List(engine.itemCount) { known.getOrNull(it) }
        var resolution: SkipResolution.Settled
        var startPositionMs: Long
        do {
            resolution = active.awaitResolution(playability)
            startPositionMs = session.persistDestination(resolution, active.origin, active.cut)
        } while (active.hasNewSkips)
        burst = null
        when (resolution) {
            is SkipResolution.Playable -> {
                val index = resolution.index
                val play = active.playWhenSettled
                registeredIndex = index
                lastReadyIndex = index
                if (resolution !is SkipResolution.ContinueTrack) {
                    playthroughId++
                    protection.release()
                }
                if (resolution is SkipResolution.PlayTrack && resolution.fromStart && play) {
                    protection.protect(index)
                }
                closure.reopen()
                engine.start(index, startPositionMs, play)
                if (!play) {
                    session.persistPause(startPositionMs, index)
                }
            }
            is SkipResolution.EndQueue -> finishQueue(resolution.lastPlayableIndex)
        }
    }

    private fun finishQueue(index: Int) {
        registeredIndex = index
        playthroughId++
        protection.release()
        closure.endQueue()
        engine.finish(index)
    }

    /** Drops the burst in progress, if any, and returns the point it started from. */
    internal fun abandonBurst(): PlaybackPoint? {
        val abandoned = burst ?: return null
        navigation?.cancel()
        burst = null
        return abandoned.point
    }

    /** The track at [index] is prepared and can be played. */
    fun onTrackReady(index: Int) {
        val active = burst
        if (active != null) {
            active.completeCheck(index, isPlayable = true)
            return
        }
        if (closure.stoppedAt != null) {
            return
        }
        lastReadyIndex = index
        if (index != registeredIndex) {
            registeredIndex = index
            playthroughId++
            protection.release()
            scope.launch { session.persistTrackEntered(index) }
        }
    }

    /**
     * The track at [index] failed. Continuity over correctness ([RF-09]): outside a burst the next track
     * takes over, and the queue only ends when there is none left.
     */
    fun onTrackFailed(index: Int) {
        val active = burst
        when {
            active != null -> active.completeCheck(index, isPlayable = false)
            !closure.isOpen -> Unit
            index + 1 < engine.itemCount -> engine.cue(index + 1)
            else -> onQueueCompleted(lastReadyIndex ?: index)
        }
    }

    /** Nothing is left to play after [index], the last playable track. */
    fun onQueueCompleted(index: Int) {
        val active = burst
        when {
            active != null -> active.completeCheck(index, isPlayable = true)
            closure.isOpen -> {
                finishQueue(index)
                scope.launch { session.persistStop(index, positionMs = 0L, cut = null) }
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

    /** A new queue replaces the active one, starting at [startIndex]. */
    fun onSessionLoaded(startIndex: Int) {
        navigation?.cancel()
        burst = null
        registeredIndex = startIndex
        lastReadyIndex = null
        playthroughId++
        protection.release()
        closure.reopen()
        engine.restoreSound()
    }
}
