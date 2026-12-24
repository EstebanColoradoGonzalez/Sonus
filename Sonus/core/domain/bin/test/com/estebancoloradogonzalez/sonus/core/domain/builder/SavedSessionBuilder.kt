package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedQueueTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/**
 * Test Data Builder for [SavedSession]: five available tracks of 4:05, paused at 1:20 of the second one. The track at
 * position `i` has the id `i + 1` and the queue item `100 + i`.
 */
class SavedSessionBuilder {
    private var tracks: List<SavedQueueTrack> = List(QUEUE_SIZE, ::trackAt)
    private var currentQueueItemId: Long? = itemId(1)
    private var positionMs: Long = 80_000
    private var resumeStatus: ResumeStatus = ResumeStatus.PAUSED
    private var repeatMode: RepeatMode = RepeatMode.OFF

    fun withCurrent(index: Int) = apply { currentQueueItemId = itemId(index) }

    /** The session points at a place that is no longer in the queue. */
    fun withLostCurrent() = apply { currentQueueItemId = 999 }

    fun withPosition(positionMs: Long) = apply { this.positionMs = positionMs }

    fun withStatus(resumeStatus: ResumeStatus) = apply { this.resumeStatus = resumeStatus }

    fun withRepeatMode(repeatMode: RepeatMode) = apply { this.repeatMode = repeatMode }

    fun withMarked(vararg indexes: Int) =
        apply {
            tracks =
                tracks.mapIndexed { index, track ->
                    if (index in indexes) track.copy(availability = TrackAvailability.UNSUPPORTED) else track
                }
        }

    fun withListeningPoint(
        index: Int,
        positionMs: Long,
    ) = apply {
        tracks = tracks.mapIndexed { i, track -> if (i == index) track.copy(listeningPointMs = positionMs) else track }
    }

    fun withDuration(durationMs: Long) = apply { tracks = tracks.map { it.copy(durationMs = durationMs) } }

    /** The queue plays in the order of [positions]. */
    fun withOrder(vararg positions: Int) =
        apply {
            tracks = tracks.mapIndexed { index, track -> track.copy(playbackPosition = positions.indexOf(index)) }
        }

    fun withoutTracks() = apply { tracks = emptyList() }

    fun build(): SavedSession =
        SavedSession(
            tracks = tracks,
            currentQueueItemId = currentQueueItemId,
            positionMs = positionMs,
            repeatMode = repeatMode,
            shuffleEnabled = false,
            resumeStatus = resumeStatus,
        )

    private fun trackAt(index: Int) =
        SavedQueueTrack(
            queueItemId = itemId(index),
            trackId = index + 1L,
            uri = "content://track/${index + 1}",
            availability = TrackAvailability.AVAILABLE,
            playbackPosition = index,
            durationMs = 245_000,
            listeningPointMs = 0,
        )

    private companion object {
        const val QUEUE_SIZE = 5

        fun itemId(index: Int): Long = 100L + index
    }
}
