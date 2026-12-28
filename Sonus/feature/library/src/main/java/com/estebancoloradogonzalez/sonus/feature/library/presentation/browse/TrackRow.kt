package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.artwork
import com.estebancoloradogonzalez.sonus.feature.library.R

/**
 * A track in the list of [node]. Tapping it plays the whole [source] from it (US-013 Scenario 1, US-034 Scenario 10,
 * US-041 Scenario 5), unless there is none or the track is marked as not playable. While it [isBlocked],
 * its controls do not answer, but look the same. [dragHandle] moves it within the list (US-036).
 */
@Composable
@Suppress("LongParameterList") // The track, what can be done with it, and its place in a list that is reordered.
internal fun TrackRow(
    track: TrackView,
    node: LibraryNode,
    source: PlaybackSource?,
    onCommand: (LibraryCommand) -> Unit,
    actions: TrackActions,
    modifier: Modifier = Modifier,
    isBlocked: Boolean = false,
    dragHandle: (@Composable () -> Unit)? = null,
) {
    val title = track.title.orLabel(R.string.library_no_title)
    val options = track.options(node, onCommand, actions)
    ListItem(
        modifier =
            if (source != null && track.availability == TrackAvailability.AVAILABLE) {
                modifier
                    .fillMaxWidth()
                    .clickable { if (!isBlocked) onCommand(LibraryCommand.PlayTrack(track.id, source)) }
            } else {
                modifier.fillMaxWidth()
            },
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                dragHandle?.invoke()
                RowArtwork(track.artwork, name = track.title)
            }
        },
        headlineContent = { Text(text = title) },
        supportingContent = {
            Text(
                text =
                    track.artistName.orLabel(R.string.library_no_artist) + " · " +
                        track.albumName.orLabel(R.string.library_no_album),
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.availability == TrackAvailability.UNSUPPORTED) {
                    Text(
                        text = stringResource(R.string.library_track_unsupported),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TrackOptionsMenu(title, options, isBlocked)
            }
        },
    )
}

/**
 * What can be done with the track in the list of [node]: only one that can be played is queued, added or edited, any of
 * a playlist can be taken out of it (US-035 RN-02), and the file of any can be deleted (US-038 RN-02).
 */
internal fun TrackView.options(
    node: LibraryNode,
    onCommand: (LibraryCommand) -> Unit,
    actions: TrackActions,
): List<TrackOption> =
    buildList {
        if (availability == TrackAvailability.AVAILABLE) {
            EnqueueMode.entries.forEach { mode ->
                add(TrackOption(mode.labelRes()) { onCommand(LibraryCommand.Enqueue(id, mode)) })
            }
            add(TrackOption(R.string.library_add_to_playlist) { actions.onAddToPlaylist(id) })
            add(TrackOption(R.string.library_edit_track) { actions.onEdit(id) })
        }
        if (node is LibraryNode.PlaylistTracks) {
            add(TrackOption(R.string.library_remove_from_playlist) { actions.onRemoveFromPlaylist(id, node) })
        }
        add(TrackOption(R.string.library_delete_file) { actions.onDeleteFile(this@options) })
    }

private fun EnqueueMode.labelRes(): Int =
    when (this) {
        EnqueueMode.PLAY_NEXT -> R.string.library_play_next
        EnqueueMode.APPEND -> R.string.library_add_to_queue
    }
