package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** In-memory [SessionRepository] exposing the durable session and the listening points by track. Adds to [queue]. */
class FakeSessionRepository(
    markers: Map<Long, Long> = emptyMap(),
    private val queue: FakeActivePlaybackDao? = null,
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

    /** `QueueItem` ids in the last original order saved, after adding or moving a track. */
    var originalOrder: List<Long>? = null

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

    override suspend fun enqueue(
        trackId: Long,
        insertion: QueueInsertion,
        queueItemIds: List<Long?>,
    ): Long? {
        writeCount++
        val dao = queue ?: return null
        val newId = FIRST_ADDED_ITEM + dao.added.size
        dao.added += ActivePlaybackItem(newId, trackId, "content://track/$trackId", TrackAvailability.AVAILABLE)
        val ids = queueItemIds.mapIndexed { index, id -> if (index == insertion.index) newId else id }
        originalOrder = ids.filterNotNull()
        playbackOrder = insertion.order.positions.mapNotNull(ids::get)
        return newId
    }

    override suspend fun removeFromQueue(
        queueItemId: Long,
        successorId: Long?,
        successorPositionMs: Long,
        podcastMarker: ResumeMarker?,
    ) {
        save(podcastMarker)
        val dao = queue ?: return
        dao.removedItems += queueItemId
        if (dao.activeQueue().isEmpty()) {
            currentQueueItemId = null
            positionMs = 0
        } else if (successorId != null) {
            currentQueueItemId = successorId
            positionMs = successorPositionMs
        }
    }

    override suspend fun reorderQueue(
        playbackIds: List<Long>,
        originalIds: List<Long>,
    ) {
        writeCount++
        playbackOrder = playbackIds
        originalOrder = originalIds
    }

    override fun observeQueue(): Flow<List<QueueTrackView>> = emptyFlow()

    private fun save(marker: ResumeMarker?) {
        writeCount++
        marker?.let { markers = markers + (it.trackId to it.positionMs) }
    }

    private companion object {
        const val FIRST_ADDED_ITEM = 900L
    }
}
