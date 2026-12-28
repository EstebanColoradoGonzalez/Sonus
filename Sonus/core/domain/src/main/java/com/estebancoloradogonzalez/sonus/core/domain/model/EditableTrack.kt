package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * What the Listener can correct of a track (US-031). [tags] only has the ones that are present: an absent tag is never
 * inferred (Invariant 4). Without [areTagsEditable] the format of the file only lets change its [contentType] (RN-14).
 * [artwork] is `null` when the file carries none (US-043).
 */
data class EditableTrack(
    val trackId: TrackId,
    val tags: Map<TagField, String>,
    val contentType: ContentType,
    val areTagsEditable: Boolean,
    val artwork: ArtworkSource? = null,
)
