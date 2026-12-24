package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipOrigin
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipResolution
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single place where the engine writes the durable session (blueprint §3 C-02, [RF-14]): the cut of a
 * pause, a seek or a stop, where it is while it sounds, the current track after any change, the end of the
 * queue, the repeat mode, shuffle and every track added to the queue, removed from it or moved within it.
 * Every surface (C1 and C3) funnels here. Resolves queue positions to their `QueueItem` and whether the
 * track is a `PODCAST`, the only type with a listening point, then delegates the transactional write to the
 * [SessionRepository] port.
 *
 * Writes are serialized in request order, so a pause issued right after a track change is never
 * overwritten by it. Positions are resolved against the queue as it was when the write was requested: a track added
 * (US-020), removed (US-021) or moved (US-022) meanwhile shifts them.
 */
@Suppress("TooManyFunctions") // One function per kind of write; the set grows story by story.
class SessionPersistenceCoordinator(
    private val loadedQueue: LoadedQueue,
    private val sessionRepository: SessionRepository,
) {
    private val writeLock = Mutex()

    /**
     * Persists `resumeStatus=PAUSED` + [positionMs] and, when the track at [currentIndex] is a
     * `PODCAST`, its resume marker. Without [isListeningPoint] the marker stays as it was: the track is at its end
     * (US-016 RN-06) or its file does not allow moving within it (US-024 RN-13). A missing/empty queue position is a
     * no-op (defensive).
     */
    suspend fun persistPause(
        positionMs: Long,
        currentIndex: Int,
        isListeningPoint: Boolean = true,
    ) = writeLock.withQueue(loadedQueue) { queue ->
        val item = queue.getOrNull(currentIndex) ?: return@withQueue
        sessionRepository.persistPause(
            positionMs = positionMs,
            podcastTrackId = item.trackId.takeIf { isListeningPoint && loadedQueue.isPodcast(it) },
        )
    }

    /**
     * Saves only the listening point of the `PODCAST` that is at [cut], leaving the session untouched (US-024 RN-06).
     * With or without it, returns after every write already requested.
     */
    suspend fun persistListeningPoint(cut: TrackCut?) =
        writeLock.withQueue(loadedQueue) { queue ->
            loadedQueue.markerFor(cut, queue)?.let { sessionRepository.saveListeningPoint(it) }
        }

    /**
     * Saves that the track at [index] is at [positionMs], and its listening point when it is a `PODCAST` that is at
     * [cut] (US-030 RN-01). A no-op when the track left the library.
     */
    suspend fun persistPosition(
        index: Int,
        positionMs: Long,
        cut: TrackCut?,
    ) = writeLock.withQueue(loadedQueue) { queue ->
        val item = queue.getOrNull(index) ?: return@withQueue
        sessionRepository.persistCurrentTrack(item.queueItemId, positionMs, loadedQueue.markerFor(cut, queue))
    }

    /** Saves that the closed session is asked to sound again (US-030 RN-03). */
    suspend fun persistOpened() = writeLock.withLock { sessionRepository.persistOpened() }

    /** What is saved, after the writes already requested; `null` when there is nothing or it cannot be read. */
    suspend fun savedSession(): SavedSession? = writeLock.withLock { sessionRepository.savedSession() }

    /** Forgets the listening point of [trackId], heard to its end, after any other write already requested. */
    suspend fun clearListeningPoint(trackId: Long) =
        writeLock.withLock { sessionRepository.clearListeningPoint(trackId) }

    /**
     * Persists [positionMs] as the new position of the track at [index] after a seek, playing or paused, and
     * as its listening point when it is a `PODCAST`, unless it [isAtEnd] (US-016 RN-04 to RN-06).
     */
    suspend fun persistSeek(
        index: Int,
        positionMs: Long,
        isAtEnd: Boolean,
    ) = writeLock.withQueue(loadedQueue) { queue ->
        val item = queue.getOrNull(index) ?: return@withQueue
        val marker = loadedQueue.markerFor(TrackCut(index, positionMs).takeUnless { isAtEnd }, queue)
        sessionRepository.persistCurrentTrack(item.queueItemId, positionMs, marker)
    }

    /**
     * What the catalog knows about each queue position: `false` when it is not playable or was purged,
     * `null` when it should be, since a damaged or deleted file is only discovered by preparing it. Waits for the
     * writes already requested, so a track just added counts.
     */
    suspend fun knownPlayability(): List<Boolean?> = savedQueue().playability()

    /** What is saved at each queue position, `null` when its track was purged, after the writes already requested. */
    suspend fun savedQueue(): List<ActivePlaybackItem?> = writeLock.withQueue(loadedQueue) { it }

    /** Position the track starts from when it is reached by moving: its listening point if it is a `PODCAST`. */
    suspend fun startPositionMsOf(trackId: Long): Long =
        if (loadedQueue.isPodcast(trackId)) sessionRepository.resumePositionMsFor(trackId) else 0L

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
            is SkipResolution.EnterTrack -> persistSkip(destination.index, fromStart = false, cut)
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
        writeLock.withQueue(loadedQueue) { queue ->
            val item = queue.getOrNull(index) ?: return@withQueue 0L
            val marker = loadedQueue.markerFor(cut, queue)
            val startPositionMs =
                when {
                    fromStart -> 0L
                    marker?.trackId == item.trackId -> marker.positionMs
                    else -> startPositionMsOf(item.trackId)
                }
            sessionRepository.persistCurrentTrack(item.queueItemId, startPositionMs, marker)
            startPositionMs
        }

    /** Registers the track at [index] as current after the engine moved to its start on its own. */
    suspend fun persistTrackEntered(index: Int) =
        writeLock.withQueue(loadedQueue) { queue ->
            val item = queue.getOrNull(index) ?: return@withQueue
            sessionRepository.persistCurrentTrack(item.queueItemId, positionMs = 0L)
        }

    /** Leaves the session stopped at [positionMs] of the track at [index], saving the `PODCAST` left at [cut]. */
    suspend fun persistStop(
        index: Int,
        positionMs: Long,
        cut: TrackCut?,
    ) = writeLock.withQueue(loadedQueue) { queue ->
        val item = queue.getOrNull(index) ?: return@withQueue
        sessionRepository.persistStopped(item.queueItemId, positionMs, loadedQueue.markerFor(cut, queue))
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
        val entries = loadedQueue.entriesIn(order)
        writeLock.withLock { sessionRepository.persistShuffle(isEnabled, entries.mapNotNull { it.queueItemId }) }
    }

    /** Saves the track that has just been added to the loaded queue as [insertion] says (US-020 RN-04). */
    suspend fun persistEnqueued(
        trackId: Long,
        insertion: QueueInsertion,
    ) {
        val entries = loadedQueue.entries.orEmpty()
        writeLock.withLock {
            entries[insertion.index].queueItemId =
                sessionRepository.enqueue(trackId, insertion, entries.map { it.queueItemId })
        }
    }

    /**
     * Saves that [removed] is no longer in the queue (US-021 RN-03). When it was the current track, [successor] is the
     * one that takes its place, starting at [successorPositionMs], and [cut] where it was left, if it must be saved.
     */
    suspend fun persistRemoved(
        removed: ActivePlaybackItem,
        cut: TrackCut?,
        successor: ActivePlaybackItem?,
        successorPositionMs: Long,
    ) = writeLock.withLock {
        val marker = cut?.takeIf { loadedQueue.isPodcast(removed.trackId) }
        sessionRepository.removeFromQueue(
            queueItemId = removed.queueItemId,
            successorId = successor?.queueItemId,
            successorPositionMs = successorPositionMs,
            podcastMarker = marker?.let { ResumeMarker(removed.trackId, it.positionMs) },
        )
    }

    /** Saves both orders of the loaded queue, which now plays in [order], after any other write already requested. */
    suspend fun persistReordered(order: QueueOrder) {
        // Read before waiting: the queue may change again meanwhile.
        val playback = loadedQueue.entriesIn(order)
        val original = loadedQueue.entries.orEmpty()
        writeLock.withLock {
            sessionRepository.reorderQueue(
                playbackIds = playback.mapNotNull { it.queueItemId },
                originalIds = original.mapNotNull { it.queueItemId },
            )
        }
    }

    /** The engine has no queue anymore, so nothing else can be saved about it. */
    fun forgetQueue() = loadedQueue.onClosed()
}

/** What the catalog says about each position: `false` when it cannot be played, `null` when it should. */
internal fun List<ActivePlaybackItem?>.playability(): List<Boolean?> =
    map { item -> if (item?.availability == TrackAvailability.AVAILABLE) null else false }

/** Runs [block] in its turn, over the queue as it is loaded now. */
private suspend fun <T> Mutex.withQueue(
    loadedQueue: LoadedQueue,
    block: suspend (List<ActivePlaybackItem?>) -> T,
): T {
    val entries = loadedQueue.entries
    return withLock { block(loadedQueue.items(entries)) }
}

private suspend fun LoadedQueue.markerFor(
    cut: TrackCut?,
    queue: List<ActivePlaybackItem?>,
): ResumeMarker? {
    val trackId = cut?.let { queue.getOrNull(it.index) }?.trackId ?: return null
    return ResumeMarker(trackId, cut.positionMs).takeIf { isPodcast(trackId) }
}
