package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/**
 * State of the dialog that confirms deleting a playlist (US-037). [playlist] is as the list showed it on opening
 * (RN-07), and `null` while it is closed. [hasFailed] lasts until it is deleted again.
 */
data class DeletePlaylistUiState(
    val playlist: PlaylistView? = null,
    val isDeleting: Boolean = false,
    val hasFailed: Boolean = false,
)
