package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * The session as it was saved (US-030, [RF-14]). [tracks] holds its queue in the original order, and
 * [currentQueueItemId] the place it was at, `null` when it is unknown.
 */
data class SavedSession(
    val tracks: List<SavedQueueTrack>,
    val currentQueueItemId: Long?,
    val positionMs: Long,
    val repeatMode: RepeatMode,
    val shuffleEnabled: Boolean,
    val resumeStatus: ResumeStatus,
) {
    /** The order the queue plays in. */
    val order: QueueOrder
        get() = QueueOrder(tracks.indices.sortedBy { tracks[it].playbackPosition })
}
