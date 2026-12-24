package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Intentions of the Listener over the dialog that creates a playlist (US-032). */
sealed interface CreatePlaylistCommand {
    /** Opens it to create an empty playlist, or one with [firstTrackId] in it (US-034 Scenario 3). */
    data class Open(val firstTrackId: TrackId? = null) : CreatePlaylistCommand

    data class ChangeName(val text: String) : CreatePlaylistCommand

    data object Create : CreatePlaylistCommand

    data object Cancel : CreatePlaylistCommand
}
