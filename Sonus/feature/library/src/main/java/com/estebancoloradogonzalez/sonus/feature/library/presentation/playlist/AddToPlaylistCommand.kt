package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Intentions of the Listener over the dialog that adds a track to a playlist (US-034). */
sealed interface AddToPlaylistCommand {
    data class Open(val trackId: TrackId) : AddToPlaylistCommand

    data class Add(val playlist: PlaylistView) : AddToPlaylistCommand

    /** The dialog that creates a playlist opens over this one, which forgets its failure. */
    data object NewPlaylist : AddToPlaylistCommand

    /** Nothing is added, or it was already with a new playlist. */
    data object Close : AddToPlaylistCommand
}
