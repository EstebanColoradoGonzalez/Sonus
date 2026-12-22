package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository

/**
 * Single place where a pause persists the exact cut (`TRG-PLAY-02`, §5.1). Both surfaces funnel here:
 * C1 (the Full Player toggle, via [SonusPlayer]) and C3 (notification/lockscreen media buttons, via
 * [PersistingPlayer.pause]). Resolves whether the current track is a `PODCAST` to also refresh its
 * `PlaybackProgress` marker (Escenario 5), then delegates the transactional write to the
 * [SessionRepository] domain port.
 */
class PauseStatePersister(
    private val activePlaybackDao: ActivePlaybackDao,
    private val sessionRepository: SessionRepository,
) {
    /**
     * Persists `resumeStatus=PAUSED` + [positionMs] and, when the track at [currentIndex] is a
     * `PODCAST`, its resume marker. A missing/empty queue position is a no-op (defensive).
     */
    suspend fun persist(
        positionMs: Long,
        currentIndex: Int,
    ) {
        val queue = activePlaybackDao.activeQueue()
        val item = queue.getOrNull(currentIndex) ?: return
        val track = activePlaybackDao.trackViewById(item.trackId)
        val podcastTrackId = item.trackId.takeIf { track?.contentType == ContentType.PODCAST }
        sessionRepository.persistPause(positionMs = positionMs, podcastTrackId = podcastTrackId)
    }
}
