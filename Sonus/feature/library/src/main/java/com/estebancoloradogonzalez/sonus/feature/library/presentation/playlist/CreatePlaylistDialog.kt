package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.runtime.Composable
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Asks for the name of a new playlist (US-032). Closing it in any way creates nothing (Scenario 6). */
@Composable
internal fun CreatePlaylistDialog(
    uiState: CreatePlaylistUiState,
    onCommand: (CreatePlaylistCommand) -> Unit,
) {
    PlaylistNameDialog(
        titleRes = R.string.library_new_playlist,
        confirmRes = R.string.create_playlist_confirm,
        errorRes = R.string.create_playlist_error.takeIf { uiState.hasFailed },
        name = uiState.name,
        canConfirm = uiState.canCreate,
        isSaving = uiState.isSaving,
        onNameChange = { onCommand(CreatePlaylistCommand.ChangeName(it)) },
        onConfirm = { onCommand(CreatePlaylistCommand.Create) },
        onCancel = { onCommand(CreatePlaylistCommand.Cancel) },
    )
}
