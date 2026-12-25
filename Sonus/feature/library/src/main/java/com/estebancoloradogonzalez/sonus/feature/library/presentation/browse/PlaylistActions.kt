package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.DeletePlaylistCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.DeletePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RenamePlaylistCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RenamePlaylistViewModel

/** What the list of playlists asks for about one of them. */
internal data class PlaylistActions(
    val onOpen: (PlaylistView) -> Unit,
    val onRename: (PlaylistView) -> Unit,
    val onDelete: (PlaylistView) -> Unit,
)

/** Sends each action to the one that does it. */
internal fun playlistActions(
    library: LibraryViewModel,
    rename: RenamePlaylistViewModel,
    delete: DeletePlaylistViewModel,
) = PlaylistActions(
    onOpen = { library.onCommand(LibraryCommand.OpenPlaylist(it)) },
    onRename = { rename.onCommand(RenamePlaylistCommand.Open(it)) },
    onDelete = { delete.onCommand(DeletePlaylistCommand.Open(it)) },
)
