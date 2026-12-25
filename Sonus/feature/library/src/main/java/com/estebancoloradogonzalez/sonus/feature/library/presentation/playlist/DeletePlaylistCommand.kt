package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/** Intentions of the Listener over the dialog that confirms deleting a playlist (US-037). */
sealed interface DeletePlaylistCommand {
    data class Open(val playlist: PlaylistView) : DeletePlaylistCommand

    data object Delete : DeletePlaylistCommand

    data object Cancel : DeletePlaylistCommand
}
