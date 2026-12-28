package com.estebancoloradogonzalez.sonus.core.domain.model

/** A track of an album whose artwork was not changed, and why. [title] is `null` when its file has none. */
data class UnchangedTrack(
    val trackId: TrackId,
    val title: String?,
    val reason: UnchangedReason,
)
