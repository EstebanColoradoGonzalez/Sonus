package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository

/**
 * In-memory [SessionRepository] that records the last `replaceActiveQueue` call and exposes fixed
 * resume markers (fakes over mocks for ports — coding-standards §5.3). Inspectable state only, no
 * business rule.
 */
class FakeSessionRepository(
    private val resumeMarkers: Map<Long, Long> = emptyMap(),
) : SessionRepository {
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

    override suspend fun resumePositionMsFor(trackId: Long): Long = resumeMarkers[trackId] ?: 0L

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
}
