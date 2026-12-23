package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository

/** In-memory [SessionRepository] exposing the durable session and the listening points by track. */
class FakeSessionRepository(
    markers: Map<Long, Long> = emptyMap(),
) : SessionRepository {
    var markers: Map<Long, Long> = markers
        private set
    var currentQueueItemId: Long? = null
    var positionMs: Long = 0
    var resumeStatus: ResumeStatus? = null
    var repeatMode: RepeatMode? = null
    var isShuffled: Boolean? = null

    /** `QueueItem` ids in the last order saved. */
    var playbackOrder: List<Long>? = null
    var writeCount: Int = 0

    override suspend fun resumePositionMsFor(trackId: Long): Long = markers[trackId] ?: 0L

    override suspend fun replaceActiveQueue(
        entries: List<QueueEntry>,
        startPlaybackPosition: Int,
        startPositionMs: Long,
    ) = Unit

    override suspend fun persistPause(
        positionMs: Long,
        podcastTrackId: Long?,
    ) {
        save(podcastTrackId?.let { ResumeMarker(it, positionMs) })
        this.positionMs = positionMs
        resumeStatus = ResumeStatus.PAUSED
    }

    override suspend fun persistCurrentTrack(
        queueItemId: Long,
        positionMs: Long,
        podcastMarker: ResumeMarker?,
    ) {
        save(podcastMarker)
        currentQueueItemId = queueItemId
        this.positionMs = positionMs
    }

    override suspend fun persistStopped(
        queueItemId: Long,
        positionMs: Long,
        podcastMarker: ResumeMarker?,
    ) {
        save(podcastMarker)
        currentQueueItemId = queueItemId
        this.positionMs = positionMs
        resumeStatus = ResumeStatus.STOPPED
    }

    override suspend fun persistRepeatMode(repeatMode: RepeatMode) {
        writeCount++
        this.repeatMode = repeatMode
    }

    override suspend fun persistShuffle(
        isEnabled: Boolean,
        queueItemIds: List<Long>,
    ) {
        writeCount++
        isShuffled = isEnabled
        playbackOrder = queueItemIds
    }

    private fun save(marker: ResumeMarker?) {
        writeCount++
        marker?.let { markers = markers + (it.trackId to it.positionMs) }
    }
}
