package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Asks for the name of a playlist, to create it (US-032) or rename it (US-033). [errorRes] is why it was not saved. */
@Composable
@Suppress("LongParameterList") // The texts and the state that differ, and every order.
internal fun PlaylistNameDialog(
    @StringRes titleRes: Int,
    @StringRes confirmRes: Int,
    @StringRes errorRes: Int?,
    name: String,
    canConfirm: Boolean,
    isSaving: Boolean,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(text = stringResource(titleRes)) },
        text = { NameField(name, isSaving, errorRes, onNameChange, onConfirm) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = canConfirm) {
                Text(text = stringResource(confirmRes))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !isSaving) {
                Text(text = stringResource(R.string.playlist_name_cancel))
            }
        },
    )
}

/**
 * It opens with the [name] selected, so that writing replaces it. Only the selection is kept here: the text is always
 * [name]. It is only read while saving, instead of disabled, to keep the keyboard if saving fails.
 */
@Composable
private fun NameField(
    name: String,
    isSaving: Boolean,
    @StringRes errorRes: Int?,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text = name, selection = TextRange(0, name.length)))
    }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    OutlinedTextField(
        value = field.copy(text = name),
        onValueChange = {
            field = it
            onNameChange(it.text)
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        readOnly = isSaving,
        label = { Text(text = stringResource(R.string.playlist_name)) },
        supportingText =
            errorRes?.let {
                {
                    Text(
                        text = stringResource(it),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            },
        isError = errorRes != null,
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        // The keyboard stays: with a name that is not valid nothing happens, and the dialog takes it away on closing.
        keyboardActions = KeyboardActions(onDone = { onConfirm() }),
    )
}
