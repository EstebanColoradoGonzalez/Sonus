package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Asks for the name of a new playlist (US-032). Closing it in any way creates nothing (Scenario 6). */
@Composable
internal fun CreatePlaylistDialog(
    uiState: CreatePlaylistUiState,
    onCommand: (CreatePlaylistCommand) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onCommand(CreatePlaylistCommand.Cancel) },
        title = { Text(text = stringResource(R.string.library_new_playlist)) },
        text = { NameField(uiState, onCommand) },
        confirmButton = {
            TextButton(onClick = { onCommand(CreatePlaylistCommand.Create) }, enabled = uiState.canCreate) {
                Text(text = stringResource(R.string.create_playlist_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onCommand(CreatePlaylistCommand.Cancel) }, enabled = !uiState.isSaving) {
                Text(text = stringResource(R.string.create_playlist_cancel))
            }
        },
    )
}

/** It is only read while saving, instead of disabled, to keep the keyboard if saving fails. */
@Composable
private fun NameField(
    uiState: CreatePlaylistUiState,
    onCommand: (CreatePlaylistCommand) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    OutlinedTextField(
        value = uiState.name,
        onValueChange = { onCommand(CreatePlaylistCommand.ChangeName(it)) },
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        readOnly = uiState.isSaving,
        label = { Text(text = stringResource(R.string.create_playlist_name)) },
        supportingText =
            if (uiState.hasFailed) {
                {
                    Text(
                        text = stringResource(R.string.create_playlist_error),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            } else {
                null
            },
        isError = uiState.hasFailed,
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        // The keyboard stays: with a blank name nothing happens, and the dialog takes it away when it closes.
        keyboardActions = KeyboardActions(onDone = { onCommand(CreatePlaylistCommand.Create) }),
    )
}
