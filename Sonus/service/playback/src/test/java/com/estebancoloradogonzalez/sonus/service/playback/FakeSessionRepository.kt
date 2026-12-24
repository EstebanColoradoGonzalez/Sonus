package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [SessionRepository] exposing the durable session and the listening points by track. Adds to [queue]. */
class FakeSessionRepository(
    markers: Map<Long, Long> = emptyMap(),
    private val queue: FakeActivePlaybackDao? = null,
) : SessionRepository {
    private val savedMarkers = MutableStateFlow(markers)
    val markers: Map<Long, Long>
        get() = savedMarkers.value

    /** The listening points, again whenever any changes. */
    val listeningPoints: Flow<List<ResumeMarker>> =
        savedMarkers.map { saved -> saved.map { (trackId, positionMs) -> ResumeMarker(trackId, positionMs) } }
    var currentQueueItemId: Long? = null
    var positionMs: Long = 0
    var resumeStatus: ResumeStatus? = null
    var repeatMode: RepeatMode? = null
    var isShuffled: Boolean? = null

    /** `QueueItem` ids in the last order saved. */
    var playbackOrder: List<Long>? = null
    var writeCount: Int = 0

    /** How long saving only a listening point takes. */
    var savingMs: Long = 0

    /** `QueueItem` ids in the last original order saved, after adding or moving a track. */
    var originalOrder: List<Long>? = null

    /** Reading the session fails. */
    var cannotBeRead: Boolean = false

    /** How long reading the session takes. */
    var readingMs: Long = 0

    /** What was saved, or `null` when nothing was played yet or it [cannotBeRead]. */
    override suspend fun savedSession(): SavedSession? {
        delay(readingMs)
        val status = resumeStatus
        if (cannotBeRead || status == null) {
            return null
        }
        val tracks =
            queue?.savedQueue().orEmpty().map { track ->
                val place = playbackOrder?.indexOf(track.queueItemId) ?: track.playbackPosition
                track.copy(playbackPosition = place, listeningPointMs = markers[track.trackId] ?: 0L)
            }
        return SavedSession(
            tracks = tracks,
            currentQueueItemId = currentQueueItemId,
            positionMs = positionMs,
            repeatMode = repeatMode ?: RepeatMode.OFF,
            shuffleEnabled = isShuffled ?: false,
            resumeStatus = status,
        )
    }

    override suspend fun persistOpened() {
        writeCount++
        resumeStatus = ResumeStatus.PAUSED
    }

    override suspend fun resumePositionMsFor(trackId: Long): Long = markers[trackId] ?: 0L

    override suspend fun saveListeningPoint(marker: ResumeMarker) {
        delay(savingMs)
        save(marker)
    }

    override suspend fun clearListeningPoint(trackId: Long) = savedMarkers.update { it - trackId }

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
        resumeStatus = ResumeStatus.PAUSED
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
        marker?.let { savedMarkers.value += it.trackId to it.positionMs }
    }

    private companion object {
        const val FIRST_ADDED_ITEM = 900L
    }
}
