package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.isTrackEnd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Owns every change of track of the active session (US-015, [RF-07]/[RF-09]): skips requested by the
 * Listener from any surface, natural advance, failures and the end of the queue. Applies the pure
 * `resolveSkips` policy over a [SkipEngine] and keeps the durable session pointing at the current track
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

    /** Keeps the earlier listening point of a track restarted by "previous" (US-015 RN-06). */
    val protection = ListeningPointProtection()

    /** Identifies the current run of a track: changes when the track changes or restarts, not on a seek. */
    var playthroughId = 0L
        private set

    /** The queue was exhausted and the session is stopped at its last playable track. */
    var isQueueEnded = false
        private set

    val isNavigating: Boolean
        get() = burst != null

    /** Track the surfaces must show: the original one until the burst settles. */
    val displayedIndex: Int
        get() = burst?.origin?.index ?: engine.currentIndex

    val displayedPositionMs: Long
        get() = burst?.origin?.positionMs ?: engine.currentPositionMs

    /** Applies one skip; a no-op without a queue, or forward once the queue has ended. */
    fun skip(direction: SkipDirection) {
        val active = burst
        when {
            engine.itemCount == 0 -> Unit
            active != null -> active.add(direction)
            isQueueEnded && direction == SkipDirection.NEXT -> Unit
            else -> startBurst(direction)
        }
    }

    private fun startBurst(direction: SkipDirection) {
        val origin = SkipOrigin(engine.currentIndex, engine.currentPositionMs, isQueueEnded)
        val isReady = lastReadyIndex == origin.index
        val isAtEnd = isTrackEnd(origin.positionMs, engine.durationMs)
        val cut =
            TrackCut(origin.index, origin.positionMs)
                .takeIf { isReady && !isQueueEnded && !isAtEnd && !protection.covers(it) }
        val started = SkipBurst(origin, cut, isOriginPlayable = isReady, engine, scope)
        started.add(direction)
        // Set before touching the engine: the event it raises publishes the navigating state.
        burst = started
        engine.silence()
        navigation = scope.launch { navigate(started) }
    }

    private suspend fun navigate(active: SkipBurst) {
        val known = session.knownPlayability()
        val playability = List(engine.itemCount) { known.getOrNull(it) }
        var resolution: SkipResolution.Settled
        var startPositionMs = 0L
        do {
            resolution = active.awaitResolution(playability)
            when (resolution) {
                is SkipResolution.PlayTrack ->
                    startPositionMs = session.persistSkip(resolution.index, resolution.fromStart, active.cut)
                is SkipResolution.EndQueue -> session.persistQueueEnd(resolution.lastPlayableIndex, active.cut)
            }
        } while (active.hasNewSkips)
        burst = null
        when (resolution) {
            is SkipResolution.PlayTrack -> {
                val index = resolution.index
                val play = active.playWhenSettled
                registeredIndex = index
                lastReadyIndex = index
                playthroughId++
                protection.release()
                if (resolution.fromStart && play) {
                    protection.protect(index)
                }
                isQueueEnded = false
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
        isQueueEnded = true
        engine.finish(index)
    }

    /** The track at [index] is prepared and can be played. */
    fun onTrackReady(index: Int) {
        val active = burst
        if (active != null) {
            active.completeCheck(index, isPlayable = true)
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
            isQueueEnded -> Unit
            index + 1 < engine.itemCount -> engine.cue(index + 1)
            else -> onQueueCompleted(lastReadyIndex ?: index)
        }
    }

    /** Nothing is left to play after [index], the last playable track. */
    fun onQueueCompleted(index: Int) {
        val active = burst
        when {
            active != null -> active.completeCheck(index, isPlayable = true)
            !isQueueEnded -> {
                finishQueue(index)
                scope.launch { session.persistQueueEnd(index, cut = null) }
            }
        }
    }

    /** Playback was resumed from any surface: the queue is no longer ended and a held burst will sound. */
    fun onPlaybackResumed() {
        isQueueEnded = false
        burst?.playWhenSettled = true
    }

    /** A pause during a burst holds its destination; otherwise it takes over the protected listening point. */
    fun onPauseRequested() {
        burst?.playWhenSettled = false
        protection.release()
    }

    /** A new queue replaces the active one, starting at [startIndex]. */
    fun onSessionLoaded(startIndex: Int) {
        navigation?.cancel()
        burst = null
        registeredIndex = startIndex
        lastReadyIndex = null
        playthroughId++
        protection.release()
        isQueueEnded = false
        engine.restoreSound()
    }
}
