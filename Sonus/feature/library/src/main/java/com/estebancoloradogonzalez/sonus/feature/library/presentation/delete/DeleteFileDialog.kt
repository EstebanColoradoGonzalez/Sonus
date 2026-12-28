package com.estebancoloradogonzalez.sonus.feature.library.presentation.delete

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.orLabel

/** Asks to confirm that a file is deleted (US-038), only while it is open. Closing it keeps the file (Scenario 3). */
@Composable
internal fun DeleteFileDialog(viewModel: DeleteFileViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val track = uiState.track ?: return
    AlertDialog(
        onDismissRequest = { viewModel.onCommand(DeleteFileCommand.Cancel) },
        title = {
            Text(text = stringResource(R.string.delete_file_title, track.title.orLabel(R.string.library_no_title)))
        },
        text = { Message(uiState) },
        confirmButton = {
            TextButton(onClick = { viewModel.onCommand(DeleteFileCommand.Delete) }, enabled = !uiState.isDeleting) {
                val label = if (uiState.isDeleting) R.string.delete_file_deleting else R.string.delete_file_confirm
                Text(text = stringResource(label))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.onCommand(DeleteFileCommand.Cancel) }, enabled = !uiState.isDeleting) {
                Text(text = stringResource(R.string.delete_file_cancel))
            }
        },
    )
}

/**
 * Which file it is, what happens to it, and why it was not deleted. It scrolls, so that long names leave room for the
 * buttons, and goes to the error, which would be out of sight when there is little room.
 */
@Composable
private fun Message(uiState: DeleteFileUiState) {
    val scrollState = rememberScrollState()
    val error = uiState.error
    LaunchedEffect(error, scrollState.maxValue) {
        if (error != null) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }
    Column(
        modifier = Modifier.verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        uiState.fileName?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }
        Text(text = consequences(uiState.playlistCount))
        if (error != null) {
            Text(
                text = stringResource(error.messageRes()),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** It is not a plural resource, for the same reason as the count of the list (`playlistTrackCount`). */
@Composable
private fun consequences(playlistCount: Int): String =
    when (playlistCount) {
        0 -> stringResource(R.string.delete_file_no_playlists)
        1 -> stringResource(R.string.delete_file_one_playlist)
        else -> stringResource(R.string.delete_file_playlists, playlistCount)
    }

@StringRes
internal fun DomainError.messageRes(): Int =
    when (this) {
        DomainError.ScanInProgress -> R.string.delete_file_error_busy
        DomainError.PermissionRevoked -> R.string.delete_file_error_permission
        DomainError.CatalogNotUpdated -> R.string.delete_file_error_library
        DomainError.StorageIo,
        DomainError.ConfirmationRequired,
        DomainError.FileUnavailable,
        is DomainError.EntityNotFound,
        DomainError.TrackInUse,
        DomainError.StorageFull,
        DomainError.ImageUnreadable,
        DomainError.TagWriteFailed,
        DomainError.PermissionDenied,
        DomainError.DuplicateSourceFolder,
        is DomainError.ScanAborted,
        DomainError.SettingsPersistenceFailed,
        DomainError.EmptyPlayableQueue,
        DomainError.ReorderMismatch,
        DomainError.NoActiveSession,
        DomainError.ValidationBlankName,
        -> R.string.delete_file_error
    }
