package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One place of the active queue as the Listener sees it (US-021). [queueItemId] identifies the place, since the same
 * track may be in several. Absent metadata is carried as-is, like in [TrackView]: [title] is `null` and
 * [artistName] is blank.
 */
data class QueueTrackView(
    val queueItemId: Long,
    val title: String?,
    val artistName: String,
    val availability: TrackAvailability,
)
