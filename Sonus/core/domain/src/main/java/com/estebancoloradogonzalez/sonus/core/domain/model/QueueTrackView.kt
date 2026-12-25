package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One place of the active queue as the Listener sees it (US-021). [queueItemId] identifies the place, since the same
 * track may be in several. Absent metadata is carried as-is, like in [TrackView]: [title] is `null` and
 * [artistName] is blank. [uri] and [fileLastModifiedMs] tell the version of its artwork (US-040).
 */
data class QueueTrackView(
    val queueItemId: Long,
    val title: String?,
    val artistName: String,
    val availability: TrackAvailability,
    val uri: String,
    val hasEmbeddedArtwork: Boolean,
    val fileLastModifiedMs: Long,
)
