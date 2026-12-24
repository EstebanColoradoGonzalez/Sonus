package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
import com.estebancoloradogonzalez.sonus.core.domain.model.SessionRestoration
import com.estebancoloradogonzalez.sonus.core.domain.model.toRestoration
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/**
 * Takes up the saved session again without playing it (US-030, `TRG-ENV-05`): loads its queue into the
 * [SkipEngine], with both orders and the modes, at the track and position that the pure `toRestoration` policy says. A
 * paused track is checked by [TrackSkipCoordinator]; a stopped one, only once it is resumed. Confined to the main
 * thread, like the engine.
 */
class SessionRestoreCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val seeks: TrackSeekCoordinator,
    private val enqueues: TrackEnqueueCoordinator,
    private val loadedQueue: LoadedQueue,
    private val session: SessionPersistenceCoordinator,
) {
    /**
     * Restores the session unless one is loaded. [isWanted] is asked once it has been read: another queue may be about
     * to be played instead, and then this one must not be seen (RN-10). Fails when there is nothing to restore.
     */
    suspend fun restore(isWanted: () -> Boolean): OperationResult<Unit> =
        enqueues.whileLoading {
            if (engine.itemCount > 0) {
                return@whileLoading OperationResult.Success(Unit)
            }
            val saved = session.savedSession()
            val restoration =
                saved?.toRestoration() ?: return@whileLoading OperationResult.Failure(DomainError.NoActiveSession)
            if (isWanted()) {
                load(saved, restoration)
            }
            OperationResult.Success(Unit)
        }

    private suspend fun load(
        saved: SavedSession,
        restoration: SessionRestoration,
    ) {
        val index = restoration.index
        val point = PlaybackPoint(index, restoration.positionMs, restoration.durationMs)
        loadedQueue.onLoaded(
            saved.tracks.map { ActivePlaybackItem(it.queueItemId, it.trackId, it.uri, it.availability) },
        )
        // Before the engine has a queue, so it takes the saved mode.
        skips.onSessionLoaded(index, saved.repeatMode)
        engine.load(saved.tracks.map { it.uri }, index)
        engine.shuffledOrder = saved.order.takeIf { saved.shuffleEnabled }
        when (saved.resumeStatus) {
            ResumeStatus.PAUSED -> {
                skips.restore(point, onHeldAtEnd = seeks::onRestoredAtEnd)
                if (!restoration.isAsSaved) {
                    session.persistPosition(index, point.positionMs, cut = null)
                }
            }
            ResumeStatus.STOPPED -> {
                skips.restoreStopped(point)
                if (!restoration.isAsSaved) {
                    session.persistStop(index, point.positionMs, cut = null)
                }
            }
        }
    }
}
