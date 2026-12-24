package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/** Intentions of the Listener over the dialog that renames a playlist (US-033). */
sealed interface RenamePlaylistCommand {
    data class Open(val playlist: PlaylistView) : RenamePlaylistCommand

    data class ChangeName(val text: String) : RenamePlaylistCommand

    data object Rename : RenamePlaylistCommand

    data object Cancel : RenamePlaylistCommand
}
