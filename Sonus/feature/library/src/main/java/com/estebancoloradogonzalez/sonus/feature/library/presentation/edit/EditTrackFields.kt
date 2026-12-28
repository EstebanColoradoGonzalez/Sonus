package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.feature.library.R

private val TEXT_FIELDS = listOf(TagField.TITLE, TagField.ARTIST, TagField.ALBUM, TagField.GENRE)
private val NUMBER_FIELDS = listOf(TagField.TRACK_NUMBER, TagField.YEAR)

/** The fields of the form, under why it could not be saved, if it could not (US-031). */
@Composable
internal fun EditTrackFields(
    uiState: EditTrackUiState,
    onCommand: (EditTrackCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(uiState.error) {
        if (uiState.error != null) {
            // The message is above everything.
            scroll.animateScrollTo(0)
        }
    }
    Column(
        modifier =
            modifier
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        uiState.error?.let { error ->
            Text(
                text = stringResource(error.messageRes()),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (uiState.edited?.areTagsEditable == false) {
            Text(text = stringResource(R.string.edit_track_format_not_editable))
        }
        EditTrackArtwork(uiState, onCommand)
        TEXT_FIELDS.forEach { TagTextField(it, uiState, onCommand, Modifier.fillMaxWidth()) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            NUMBER_FIELDS.forEach { TagTextField(it, uiState, onCommand, Modifier.weight(1f)) }
        }
        AlbumNumberingSection(uiState, onCommand)
        TypeSelector(uiState, onCommand)
    }
}

@Composable
private fun TagTextField(
    field: TagField,
    uiState: EditTrackUiState,
    onCommand: (EditTrackCommand) -> Unit,
    modifier: Modifier,
) {
    val isInvalid = field in uiState.invalidFields
    val isNumber = field in NUMBER_FIELDS
    OutlinedTextField(
        value = uiState.textOf(field),
        onValueChange = { onCommand(EditTrackCommand.ChangeTag(field, it)) },
        modifier = modifier,
        enabled = uiState.edited?.areTagsEditable == true && !uiState.isSaving,
        label = { Text(text = stringResource(field.labelRes())) },
        placeholder = field.absentRes()?.let { { Text(text = stringResource(it)) } },
        supportingText = supportingText(field, uiState),
        isError = isInvalid,
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (isNumber) KeyboardType.Number else KeyboardType.Text,
                imeAction = if (field == TagField.YEAR) ImeAction.Done else ImeAction.Next,
            ),
    )
}

/** Why the text is not valid or, for the number of the track, its place in the album (US-042). */
private fun supportingText(
    field: TagField,
    uiState: EditTrackUiState,
): (@Composable () -> Unit)? {
    val invalidRes = field.invalidRes()?.takeIf { field in uiState.invalidFields }
    return if (invalidRes != null) {
        { Text(text = stringResource(invalidRes)) }
    } else if (field == TagField.TRACK_NUMBER && uiState.isAlbumHelpShown) {
        { TrackNumberHelp(uiState.tracksWithSameNumber) }
    } else {
        null
    }
}

@Composable
private fun TypeSelector(
    uiState: EditTrackUiState,
    onCommand: (EditTrackCommand) -> Unit,
) {
    Column(modifier = Modifier.selectableGroup()) {
        Text(text = stringResource(R.string.edit_track_type), style = MaterialTheme.typography.labelLarge)
        ContentType.entries.forEach { type ->
            val isSelected = uiState.edited?.contentType == type
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isSelected,
                            enabled = !uiState.isSaving,
                            role = Role.RadioButton,
                            onClick = { onCommand(EditTrackCommand.ChangeType(type)) },
                        )
                        .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = isSelected, onClick = null, enabled = !uiState.isSaving)
                Text(text = stringResource(type.labelRes()))
            }
        }
        uiState.typeFileState.messageRes()?.let {
            Text(text = stringResource(it), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@StringRes
private fun TagField.labelRes(): Int =
    when (this) {
        TagField.TITLE -> R.string.edit_track_field_title
        TagField.ARTIST -> R.string.edit_track_field_artist
        TagField.ALBUM -> R.string.edit_track_field_album
        TagField.GENRE -> R.string.edit_track_field_genre
        TagField.TRACK_NUMBER -> R.string.edit_track_field_track_number
        TagField.YEAR -> R.string.edit_track_field_year
    }

/** What the library shows without the tag. Numbers show nothing. */
@StringRes
private fun TagField.absentRes(): Int? =
    when (this) {
        TagField.TITLE -> R.string.library_no_title
        TagField.ARTIST -> R.string.library_no_artist
        TagField.ALBUM -> R.string.library_no_album
        TagField.GENRE -> R.string.library_no_genre
        TagField.TRACK_NUMBER, TagField.YEAR -> null
    }

/** Why the text is not valid. Any other text is. */
@StringRes
private fun TagField.invalidRes(): Int? =
    when (this) {
        TagField.TRACK_NUMBER -> R.string.edit_track_invalid_track_number
        TagField.YEAR -> R.string.edit_track_invalid_year
        TagField.TITLE, TagField.ARTIST, TagField.ALBUM, TagField.GENRE -> null
    }

@StringRes
private fun ContentType.labelRes(): Int =
    when (this) {
        ContentType.MUSIC -> R.string.edit_track_type_music
        ContentType.PODCAST -> R.string.edit_track_type_podcast
        ContentType.UNKNOWN -> R.string.edit_track_type_unknown
    }

/** Why the type is not in the file yet, if it is not (US-046). */
@StringRes
private fun TypeFileState.messageRes(): Int? =
    when (this) {
        TypeFileState.UP_TO_DATE -> null
        TypeFileState.PENDING -> R.string.edit_track_type_pending
        TypeFileState.NO_PERMISSION -> R.string.edit_track_error_permission
    }

@StringRes
private fun DomainError.messageRes(): Int =
    when (this) {
        DomainError.TrackInUse -> R.string.edit_track_error_in_use
        DomainError.ScanInProgress -> R.string.edit_track_error_scanning
        DomainError.PermissionRevoked -> R.string.edit_track_error_permission
        DomainError.StorageFull -> R.string.edit_track_error_storage_full
        DomainError.TagWriteFailed,
        DomainError.FileUnavailable,
        DomainError.ConfirmationRequired,
        DomainError.ImageUnreadable,
        DomainError.CatalogNotUpdated,
        DomainError.PermissionDenied,
        DomainError.DuplicateSourceFolder,
        is DomainError.EntityNotFound,
        is DomainError.ScanAborted,
        DomainError.SettingsPersistenceFailed,
        DomainError.EmptyPlayableQueue,
        DomainError.ReorderMismatch,
        DomainError.NoActiveSession,
        DomainError.ValidationBlankName,
        DomainError.StorageIo,
        -> R.string.edit_track_error_failed
    }
