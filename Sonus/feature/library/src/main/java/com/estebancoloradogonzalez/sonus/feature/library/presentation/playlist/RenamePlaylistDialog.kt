package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.runtime.Composable
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Asks for the new name of a playlist (US-033). Closing it in any way keeps the one it has (Scenario 8). */
@Composable
internal fun RenamePlaylistDialog(
    uiState: RenamePlaylistUiState,
    onCommand: (RenamePlaylistCommand) -> Unit,
) {
    PlaylistNameDialog(
        titleRes = R.string.rename_playlist_title,
        confirmRes = R.string.rename_playlist_confirm,
        errorRes = R.string.rename_playlist_error.takeIf { uiState.hasFailed },
        name = uiState.name,
        canConfirm = uiState.canRename,
        isSaving = uiState.isSaving,
        onNameChange = { onCommand(RenamePlaylistCommand.ChangeName(it)) },
        onConfirm = { onCommand(RenamePlaylistCommand.Rename) },
        onCancel = { onCommand(RenamePlaylistCommand.Cancel) },
    )
}
