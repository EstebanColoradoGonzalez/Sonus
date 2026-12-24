package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * A playlist as the library lists it (US-032): the Listener's own way of organizing the audio ([RF-05]). [trackCount]
 * leaves out the `MISSING` tracks, which no list shows (US-034 RN-11).
 */
data class PlaylistView(
    val id: PlaylistId,
    val name: String,
    val trackCount: Int,
)
