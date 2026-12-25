package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Asks to confirm that the [playlist] is deleted (US-037). Closing it in any way keeps the playlist (Scenario 3). */
@Composable
internal fun DeletePlaylistDialog(
    playlist: PlaylistView,
    uiState: DeletePlaylistUiState,
    onCommand: (DeletePlaylistCommand) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onCommand(DeletePlaylistCommand.Cancel) },
        title = { Text(text = stringResource(R.string.delete_playlist_title, playlist.name)) },
        text = { Message(trackCount = playlist.trackCount, hasFailed = uiState.hasFailed) },
        confirmButton = {
            TextButton(onClick = { onCommand(DeletePlaylistCommand.Delete) }, enabled = !uiState.isDeleting) {
                Text(text = stringResource(R.string.delete_playlist_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onCommand(DeletePlaylistCommand.Cancel) }, enabled = !uiState.isDeleting) {
                Text(text = stringResource(R.string.delete_playlist_cancel))
            }
        },
    )
}

/**
 * What happens to the tracks, and why it was not deleted. It scrolls, so that a long name leaves room for the buttons,
 * and goes to the error, which would be out of sight when there is little room.
 */
@Composable
private fun Message(
    trackCount: Int,
    hasFailed: Boolean,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(hasFailed, scrollState.maxValue) {
        if (hasFailed) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }
    Column(modifier = Modifier.verticalScroll(scrollState)) {
        Text(text = tracksMessage(trackCount))
        if (hasFailed) {
            Text(
                text = stringResource(R.string.delete_playlist_error),
                modifier =
                    Modifier
                        .padding(top = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** It is not a plural resource, for the same reason as the count of the list (`playlistTrackCount`). */
@Composable
private fun tracksMessage(trackCount: Int): String =
    when (trackCount) {
        0 -> stringResource(R.string.delete_playlist_no_tracks)
        1 -> stringResource(R.string.delete_playlist_one_track)
        else -> stringResource(R.string.delete_playlist_tracks, trackCount)
    }
