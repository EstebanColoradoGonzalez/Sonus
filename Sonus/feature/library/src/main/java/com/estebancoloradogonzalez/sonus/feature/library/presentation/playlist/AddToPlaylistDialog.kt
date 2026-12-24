package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.playlistTrackCount

/**
 * Asks for the playlist where the track goes (US-034). [onNewPlaylist] creates one with it. Only the list scrolls, so
 * the buttons are always on screen. Closing it in any way adds nothing (Scenario 5).
 */
@Composable
internal fun AddToPlaylistDialog(
    uiState: AddToPlaylistUiState,
    onCommand: (AddToPlaylistCommand) -> Unit,
    onNewPlaylist: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onCommand(AddToPlaylistCommand.Close) },
        title = { Text(text = stringResource(R.string.library_add_to_playlist)) },
        text = {
            Column {
                TextButton(onClick = onNewPlaylist, enabled = !uiState.isSaving) {
                    Text(text = stringResource(R.string.library_new_playlist))
                }
                PlaylistOptions(
                    playlists = uiState.playlists,
                    enabled = !uiState.isSaving,
                    onSelect = { onCommand(AddToPlaylistCommand.Add(it)) },
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (uiState.hasFailed) {
                    Text(
                        text = stringResource(R.string.add_to_playlist_error),
                        modifier =
                            Modifier
                                .padding(top = 8.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCommand(AddToPlaylistCommand.Close) }, enabled = !uiState.isSaving) {
                Text(text = stringResource(R.string.playlist_name_cancel))
            }
        },
    )
}

@Composable
private fun PlaylistOptions(
    playlists: List<PlaylistView>?,
    enabled: Boolean,
    onSelect: (PlaylistView) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        playlists == null -> CircularProgressIndicator(modifier = modifier)
        playlists.isEmpty() -> Text(text = stringResource(R.string.library_empty_playlists), modifier = modifier)
        else ->
            LazyColumn(modifier = modifier) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistOption(playlist, enabled, onClick = { onSelect(playlist) })
                }
            }
    }
}

@Composable
private fun PlaylistOption(
    playlist: PlaylistView,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = playlist.name,
            modifier = Modifier.weight(1f),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(text = playlistTrackCount(playlist.trackCount), style = MaterialTheme.typography.bodySmall)
    }
}
