package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single place where the engine writes the durable session (blueprint §3 C-02, [RF-14]): the cut of a
 * pause, a seek or a stop, the current track after any change, the end of the queue, the repeat mode and shuffle.
 * Every surface (C1 and C3) funnels here. Resolves queue positions to their `QueueItem` and whether the
 * track is a `PODCAST`, the only type with a listening point, then delegates the transactional write to the
 * [SessionRepository] port.
 *
 * Writes are serialized in request order, so a pause issued right after a track change is never
 * overwritten by it.
 */
class SessionPersistenceCoordinator(
    private val loadedQueue: LoadedQueue,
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
        val item = loadedQueue.items().getOrNull(currentIndex) ?: return@withLock
        sessionRepository.persistPause(
            positionMs = positionMs,
            podcastTrackId = item.trackId.takeIf { !isAtEnd && loadedQueue.isPodcast(it) },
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
        val queue = loadedQueue.items()
        val item = queue.getOrNull(index) ?: return@withLock
        val marker = queue.markerFor(TrackCut(index, positionMs).takeUnless { isAtEnd })
        sessionRepository.persistCurrentTrack(item.queueItemId, positionMs, marker)
    }

    /**
     * What the catalog knows about each queue position: `false` when it is not playable or was purged,
     * `null` when it should be, since a damaged or deleted file is only discovered by preparing it.
     */
    suspend fun knownPlayability(): List<Boolean?> =
        loadedQueue.items().map { item ->
            if (item?.availability == TrackAvailability.AVAILABLE) null else false
        }

    /**
     * Registers where a burst that began at [origin] leads. [cut] is where the original track was left, when
     * it must be saved. Returns the position the destination must start from.
     */
    suspend fun persistDestination(
        destination: SkipResolution.Settled,
        origin: SkipOrigin,
        cut: TrackCut?,
    ): Long =
        when (destination) {
            is SkipResolution.PlayTrack -> persistSkip(destination.index, destination.fromStart, cut)
            // Nothing to write: stopping already saved this very point.
            is SkipResolution.ContinueTrack -> origin.positionMs
            is SkipResolution.EnterTrack -> {
                persistTrackEntered(destination.index)
                0L
            }
            is SkipResolution.EndQueue -> {
                persistStop(destination.lastPlayableIndex, positionMs = 0L, cut)
                0L
            }
        }

    /**
     * Registers the track at [index] as current after a skip, saving the listening point of the
     * `PODCAST` left at [cut]. Returns the position it must start from: its listening point when it is a
     * `PODCAST` reached by moving, the beginning otherwise or when [fromStart].
     */
    private suspend fun persistSkip(
        index: Int,
        fromStart: Boolean,
        cut: TrackCut?,
    ): Long =
        writeLock.withLock {
            val queue = loadedQueue.items()
            val item = queue.getOrNull(index) ?: return@withLock 0L
            val marker = queue.markerFor(cut)
            val startPositionMs =
                when {
                    fromStart || !loadedQueue.isPodcast(item.trackId) -> 0L
                    marker?.trackId == item.trackId -> marker.positionMs
                    else -> sessionRepository.resumePositionMsFor(item.trackId)
                }
            sessionRepository.persistCurrentTrack(item.queueItemId, startPositionMs, marker)
            startPositionMs
        }

    /** Registers the track at [index] as current after the engine moved to it on its own. */
    suspend fun persistTrackEntered(index: Int) =
        writeLock.withLock {
            val item = loadedQueue.items().getOrNull(index) ?: return@withLock
            sessionRepository.persistCurrentTrack(item.queueItemId, positionMs = 0L)
        }

    /** Leaves the session stopped at [positionMs] of the track at [index], saving the `PODCAST` left at [cut]. */
    suspend fun persistStop(
        index: Int,
        positionMs: Long,
        cut: TrackCut?,
    ) = writeLock.withLock {
        val queue = loadedQueue.items()
        val item = queue.getOrNull(index) ?: return@withLock
        sessionRepository.persistStopped(item.queueItemId, positionMs, queue.markerFor(cut))
    }

    /** Saves the repeat mode, after any other write already requested. */
    suspend fun persistRepeatMode(repeatMode: RepeatMode) =
        writeLock.withLock { sessionRepository.persistRepeatMode(repeatMode) }

    /** Saves whether shuffle is on and the [order] of the queue loaded now, after any other write already requested. */
    suspend fun persistShuffle(
        isEnabled: Boolean,
        order: QueueOrder,
    ) {
        // Read before waiting: another queue may be loaded meanwhile.
        val queueItemIds = loadedQueue.idsIn(order)
        writeLock.withLock { sessionRepository.persistShuffle(isEnabled, queueItemIds) }
    }

    private suspend fun List<ActivePlaybackItem?>.markerFor(cut: TrackCut?): ResumeMarker? {
        val trackId = cut?.let { getOrNull(it.index) }?.trackId ?: return null
        return ResumeMarker(trackId, cut.positionMs).takeIf { loadedQueue.isPodcast(trackId) }
    }
}
