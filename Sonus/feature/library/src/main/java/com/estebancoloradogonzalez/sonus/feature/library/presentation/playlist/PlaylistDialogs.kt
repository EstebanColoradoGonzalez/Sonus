package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

/** The dialogs of the playlists tab, each one only while it is open. */
@Composable
internal fun PlaylistDialogs(
    createPlaylistViewModel: CreatePlaylistViewModel,
    renamePlaylistViewModel: RenamePlaylistViewModel,
) {
    val createUiState by createPlaylistViewModel.uiState.collectAsState()
    val renameUiState by renamePlaylistViewModel.uiState.collectAsState()
    if (createUiState.isOpen) {
        CreatePlaylistDialog(uiState = createUiState, onCommand = createPlaylistViewModel::onCommand)
    }
    if (renameUiState.isOpen) {
        RenamePlaylistDialog(uiState = renameUiState, onCommand = renamePlaylistViewModel::onCommand)
    }
}
