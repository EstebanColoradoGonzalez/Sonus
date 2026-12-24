package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/**
 * State of the dialog that adds a track to a playlist (US-034). [trackId] is `null` while it is closed, and [playlists]
 * until they are loaded. [hasFailed] lasts until another order, so it is part of the state and not a notice.
 */
data class AddToPlaylistUiState(
    val trackId: TrackId? = null,
    val playlists: List<PlaylistView>? = null,
    val isSaving: Boolean = false,
    val hasFailed: Boolean = false,
) {
    val isOpen: Boolean get() = trackId != null
}
