package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One place of the saved queue with what restoring it needs (US-030). [playbackPosition] only tells which one plays
 * before another: a track that left the library leaves a gap. [listeningPointMs] is `0` unless it is a `PODCAST` that
 * has one.
 */
data class SavedQueueTrack(
    val queueItemId: Long,
    val trackId: TrackId,
    val uri: String,
    val availability: TrackAvailability,
    val playbackPosition: Int,
    val durationMs: Long,
    val listeningPointMs: Long,
)
