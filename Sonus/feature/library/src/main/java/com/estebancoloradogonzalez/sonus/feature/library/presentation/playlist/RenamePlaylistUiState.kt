package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.normalizePlaylistName

/**
 * State of the dialog that renames a playlist (US-033). [playlist] has the current name, and is `null` while it is
 * closed. [hasFailed] lasts until the name changes or it is saved again, so it is part of the state and not a notice.
 */
data class RenamePlaylistUiState(
    val playlist: PlaylistView? = null,
    val name: String = "",
    val isSaving: Boolean = false,
    val hasFailed: Boolean = false,
) {
    val isOpen: Boolean get() = playlist != null

    /** What would be saved is a name, and not the current one (RN-02). */
    val canRename: Boolean
        get() =
            normalizePlaylistName(name).let { newName ->
                !isSaving && isOpen && newName.isNotEmpty() && newName != playlist?.name
            }
}
