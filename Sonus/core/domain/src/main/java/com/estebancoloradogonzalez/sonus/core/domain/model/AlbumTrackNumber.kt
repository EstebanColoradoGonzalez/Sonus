package com.estebancoloradogonzalez.sonus.core.domain.model

/** Place of a track in its album (US-042). [number] and [title] are `null` when the tag is absent (Invariant 4). */
data class AlbumTrackNumber(
    val trackId: TrackId,
    val number: Int?,
    val title: String?,
)
