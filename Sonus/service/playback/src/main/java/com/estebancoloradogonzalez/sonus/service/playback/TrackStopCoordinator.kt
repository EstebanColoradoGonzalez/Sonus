package com.estebancoloradogonzalez.sonus.service.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Owns stopping and resuming the session (US-017, `TRG-PLAY-06`), whatever surface it comes from. Stopping
 * prevails over a track being prepared and over the pending skips of [TrackSkipCoordinator], and persists the
 * session and the listening point right away through [SessionPersistenceCoordinator]. Confined to the main
 * thread, like the engine.
 */
class TrackStopCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
) {
    private val closure = skips.closure

    /** Stops where the surfaces show the session to be; a no-op when there is nothing to stop. */
    fun stop() {
        val canStop = skips.isNavigating || closure.isOpen
        if (engine.itemCount == 0 || !canStop) {
            return
        }
        if (closure.isQueueEmptied) {
            skips.closeSession()
            return
        }
        skips.failures.abandon()
        val point = skips.abandonBurst() ?: skips.displayedPoint
        if (closure.isQueueEnded) {
            // The abandoned skips had left an ended queue, which stays ended.
            engine.finish(point.index)
            scope.launch { session.persistStop(point.index, positionMs = 0L, cut = null) }
        } else {
            close(point)
        }
    }

    private fun close(point: PlaybackPoint) {
        val cut = TrackCut(point.index, point.positionMs).takeIf { isNewListeningPoint(it, point) }
        val stoppedAt = point.asDisplayed()
        // Set before touching the engine: the event it raises publishes the state.
        closure.stop(stoppedAt)
        engine.stop()
        scope.launch { session.persistStop(stoppedAt.index, stoppedAt.positionMs, cut) }
    }

    /** A session that was already stopped saved its listening point back then. */
    private fun isNewListeningPoint(
        cut: TrackCut,
        point: PlaybackPoint,
    ): Boolean =
        closure.isOpen &&
            !point.isAtEnd &&
            engine.isSeekable &&
            !skips.protection.covers(cut) &&
            skips.protection.hasSounded(Playthrough(skips.playthroughId, cut.index))

    /**
     * Resumes the stopped session, which finishes a track stopped at its very end (US-024 RN-05); a no-op when it is
     * not stopped, also once the queue has ended.
     */
    fun resume() {
        val stoppedAt = closure.stoppedAt
        if (stoppedAt != null && !skips.isNavigating) {
            if (stoppedAt.isAtEnd) {
                skips.forgetListeningPoint(stoppedAt.index)
            }
            skips.startBurst(direction = null)
        }
    }
}
