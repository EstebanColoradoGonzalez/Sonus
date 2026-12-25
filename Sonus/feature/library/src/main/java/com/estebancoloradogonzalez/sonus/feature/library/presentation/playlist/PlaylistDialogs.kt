package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

/** The dialogs about playlists, each one only while it is open. The one that creates them goes over the others. */
@Composable
internal fun PlaylistDialogs(
    addToPlaylistViewModel: AddToPlaylistViewModel,
    createPlaylistViewModel: CreatePlaylistViewModel,
    renamePlaylistViewModel: RenamePlaylistViewModel,
    deletePlaylistViewModel: DeletePlaylistViewModel,
) {
    val addUiState by addToPlaylistViewModel.uiState.collectAsState()
    val createUiState by createPlaylistViewModel.uiState.collectAsState()
    val renameUiState by renamePlaylistViewModel.uiState.collectAsState()
    val deleteUiState by deletePlaylistViewModel.uiState.collectAsState()
    if (addUiState.isOpen) {
        AddToPlaylistDialog(
            uiState = addUiState,
            onCommand = addToPlaylistViewModel::onCommand,
            onNewPlaylist = {
                addToPlaylistViewModel.onCommand(AddToPlaylistCommand.NewPlaylist)
                createPlaylistViewModel.onCommand(CreatePlaylistCommand.Open(addUiState.trackId))
            },
        )
    }
    if (createUiState.isOpen) {
        CreatePlaylistDialog(uiState = createUiState, onCommand = createPlaylistViewModel::onCommand)
    }
    if (renameUiState.isOpen) {
        RenamePlaylistDialog(uiState = renameUiState, onCommand = renamePlaylistViewModel::onCommand)
    }
    deleteUiState.playlist?.let { playlist ->
        DeletePlaylistDialog(playlist, uiState = deleteUiState, onCommand = deletePlaylistViewModel::onCommand)
    }
}
