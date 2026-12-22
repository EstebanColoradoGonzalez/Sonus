package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single place where the engine writes the durable session (blueprint §3 C-02, [RF-14]): the cut of a
 * pause or a seek, the current track after any change and the end of the queue. Every surface (C1 and C3) funnels
 * here. Resolves queue positions to their `QueueItem` and whether the track is a `PODCAST`, the only type
 * with a listening point, then delegates the transactional write to the [SessionRepository] port.
 *
 * Writes are serialized in request order, so a pause issued right after a track change is never
 * overwritten by it.
 */
class SessionPersistenceCoordinator(
    private val activePlaybackDao: ActivePlaybackDao,
    private val sessionRepository: SessionRepository,
) {
    private val writeLock = Mutex()

    /**
     * Persists `resumeStatus=PAUSED` + [positionMs] and, when the track at [currentIndex] is a
     * `PODCAST`, its resume marker unless it [isAtEnd] (US-016 RN-06). A missing/empty queue
     * position is a no-op (defensive).
     */
    suspend fun persistPause(
        positionMs: Long,
        currentIndex: Int,
        isAtEnd: Boolean = false,
    ) = writeLock.withLock {
        val item = activePlaybackDao.activeQueue().getOrNull(currentIndex) ?: return@withLock
        sessionRepository.persistPause(
            positionMs = positionMs,
            podcastTrackId = item.trackId.takeIf { !isAtEnd && isPodcast(it) },
        )
    }

    /**
     * Persists [positionMs] as the new position of the track at [index] after a seek, playing or paused, and
     * as its listening point when it is a `PODCAST`, unless it [isAtEnd] (US-016 RN-04 to RN-06).
     */
    suspend fun persistSeek(
        index: Int,
        positionMs: Long,
        isAtEnd: Boolean,
    ) = writeLock.withLock {
        val queue = activePlaybackDao.activeQueue()
        val item = queue.getOrNull(index) ?: return@withLock
        val marker = queue.markerFor(TrackCut(index, positionMs).takeUnless { isAtEnd })
        sessionRepository.persistCurrentTrack(item.queueItemId, positionMs, marker)
    }

    /**
     * What the catalog knows about each queue position: `false` when it is not playable, `null` when it
     * should be, since a damaged or deleted file is only discovered by preparing it.
     */
    suspend fun knownPlayability(): List<Boolean?> =
        activePlaybackDao.activeQueue().map { item ->
            if (item.availability == TrackAvailability.AVAILABLE) null else false
        }

    /**
     * Registers the track at [index] as current after a skip, saving the listening point of the
     * `PODCAST` left at [cut]. Returns the position it must start from: its listening point when it is a
     * `PODCAST` reached by moving, the beginning otherwise or when [fromStart].
     */
    suspend fun persistSkip(
        index: Int,
        fromStart: Boolean,
        cut: TrackCut?,
    ): Long =
        writeLock.withLock {
            val queue = activePlaybackDao.activeQueue()
            val item = queue.getOrNull(index) ?: return@withLock 0L
            val marker = queue.markerFor(cut)
            val startPositionMs =
                when {
                    fromStart || !isPodcast(item.trackId) -> 0L
                    marker?.trackId == item.trackId -> marker.positionMs
                    else -> sessionRepository.resumePositionMsFor(item.trackId)
                }
            sessionRepository.persistCurrentTrack(item.queueItemId, startPositionMs, marker)
            startPositionMs
        }

    /** Registers the track at [index] as current after the engine moved to it on its own. */
    suspend fun persistTrackEntered(index: Int) =
        writeLock.withLock {
            val item = activePlaybackDao.activeQueue().getOrNull(index) ?: return@withLock
            sessionRepository.persistCurrentTrack(item.queueItemId, positionMs = 0L)
        }

    /** Leaves the session stopped at the start of [index], saving the `PODCAST` left at [cut]. */
    suspend fun persistQueueEnd(
        index: Int,
        cut: TrackCut?,
    ) = writeLock.withLock {
        val queue = activePlaybackDao.activeQueue()
        val item = queue.getOrNull(index) ?: return@withLock
        sessionRepository.persistQueueEnd(item.queueItemId, queue.markerFor(cut))
    }

    private suspend fun List<ActivePlaybackItem>.markerFor(cut: TrackCut?): ResumeMarker? {
        val trackId = cut?.let { getOrNull(it.index) }?.trackId ?: return null
        return ResumeMarker(trackId, cut.positionMs).takeIf { isPodcast(trackId) }
    }

    private suspend fun isPodcast(trackId: Long): Boolean =
        activePlaybackDao.trackViewById(trackId)?.contentType == ContentType.PODCAST
}
