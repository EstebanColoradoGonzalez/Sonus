package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory [SessionRepository] that records the last `replaceActiveQueue` call and exposes fixed
 * resume markers (fakes over mocks for ports — coding-standards §5.3). Inspectable state only, no
 * business rule.
 */
class FakeSessionRepository(
    resumeMarkers: Map<Long, Long> = emptyMap(),
) : SessionRepository {
    /** Listening points by track. */
    var resumeMarkers: Map<Long, Long> = resumeMarkers
        private set
    var replaceCallCount: Int = 0
    var replacedEntries: List<QueueEntry>? = null
    var replacedStartPlaybackPosition: Int? = null
    var replacedStartPositionMs: Long? = null

    var persistPauseCallCount: Int = 0
    var pausedPositionMs: Long? = null
    var pausedPodcastTrackId: Long? = null

    var currentQueueItemId: Long? = null
    var stoppedQueueItemId: Long? = null
    var repeatMode: RepeatMode? = null
    var isShuffled: Boolean? = null
    var playbackOrder: List<Long>? = null

    /** The saved queue in the order it plays. */
    var queue: List<QueueTrackView> = emptyList()

    /** Not used by the use cases: the engine reads the session. */
    override suspend fun savedSession(): SavedSession? = null

    /** Not used by the use cases: the engine saves that the session goes on. */
    override suspend fun persistOpened() = Unit

    override suspend fun resumePositionMsFor(trackId: Long): Long = resumeMarkers[trackId] ?: 0L

    override suspend fun saveListeningPoint(marker: ResumeMarker) {
        resumeMarkers = resumeMarkers + (marker.trackId to marker.positionMs)
    }

    override suspend fun clearListeningPoint(trackId: Long) {
        resumeMarkers = resumeMarkers - trackId
    }

    override suspend fun replaceActiveQueue(
        entries: List<QueueEntry>,
        startPlaybackPosition: Int,
        startPositionMs: Long,
    ) {
        replaceCallCount++
        replacedEntries = entries
        replacedStartPlaybackPosition = startPlaybackPosition
        replacedStartPositionMs = startPositionMs
    }

    override suspend fun persistPause(
        positionMs: Long,
        podcastTrackId: Long?,
    ) {
        persistPauseCallCount++
        pausedPositionMs = positionMs
        pausedPodcastTrackId = podcastTrackId
    }

    override suspend fun persistCurrentTrack(
        queueItemId: Long,
        positionMs: Long,
        podcastMarker: ResumeMarker?,
    ) {
        currentQueueItemId = queueItemId
    }

    override suspend fun persistStopped(
        queueItemId: Long,
        positionMs: Long,
        podcastMarker: ResumeMarker?,
    ) {
        stoppedQueueItemId = queueItemId
    }

    override suspend fun persistRepeatMode(repeatMode: RepeatMode) {
        this.repeatMode = repeatMode
    }

    override suspend fun persistShuffle(
        isEnabled: Boolean,
        queueItemIds: List<Long>,
    ) {
        isShuffled = isEnabled
        playbackOrder = queueItemIds
    }

    /** Not used by the use cases: the engine saves what is added. */
    override suspend fun enqueue(
        trackId: Long,
        insertion: QueueInsertion,
        queueItemIds: List<Long?>,
    ): Long? = null

    /** Not used by the use cases: the engine saves what is removed. */
    override suspend fun removeFromQueue(
        queueItemId: Long,
        successorId: Long?,
        successorPositionMs: Long,
        podcastMarker: ResumeMarker?,
    ) = Unit

    /** Not used by the use cases: the engine saves what is moved. */
    override suspend fun reorderQueue(
        playbackIds: List<Long>,
        originalIds: List<Long>,
    ) = Unit

    override fun observeQueue(): Flow<List<QueueTrackView>> = flowOf(queue)
}
