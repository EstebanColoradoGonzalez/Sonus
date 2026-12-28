package com.estebancoloradogonzalez.sonus.core.domain.model

/** A track of an [AlbumArtworkPlan]. [exclusion] is why it is not going to be changed, or `null` when it is. */
data class AlbumArtworkEntry(
    val trackId: TrackId,
    val title: String?,
    val exclusion: UnchangedReason?,
)
