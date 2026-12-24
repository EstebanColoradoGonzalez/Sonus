package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

/** Intentions of the Listener over the dialog that creates a playlist (US-032). */
sealed interface CreatePlaylistCommand {
    data object Open : CreatePlaylistCommand

    data class ChangeName(val text: String) : CreatePlaylistCommand

    data object Create : CreatePlaylistCommand

    data object Cancel : CreatePlaylistCommand
}
