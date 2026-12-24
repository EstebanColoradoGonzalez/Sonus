package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.normalizePlaylistName

/**
 * State of the dialog that creates a playlist (US-032). [hasFailed] lasts until the name changes or it is created
 * again, so it is part of the state and not a notice.
 */
data class CreatePlaylistUiState(
    val isOpen: Boolean = false,
    val name: String = "",
    val isSaving: Boolean = false,
    val hasFailed: Boolean = false,
) {
    val canCreate: Boolean get() = !isSaving && normalizePlaylistName(name).isNotEmpty()
}
