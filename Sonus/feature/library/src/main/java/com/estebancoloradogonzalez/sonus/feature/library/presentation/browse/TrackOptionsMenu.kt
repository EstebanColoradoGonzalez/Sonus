package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.feature.library.R

/**
 * Button of a track, named [title], that opens the ways to add it to the queue (US-020) or to a playlist (US-034), and
 * its editor (US-031).
 */
@Composable
internal fun TrackOptionsMenu(
    title: String,
    onEnqueue: (EnqueueMode) -> Unit,
    onAddToPlaylist: () -> Unit,
    onEdit: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.library_track_options, title),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            EnqueueMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(mode.labelRes())) },
                    onClick = {
                        expanded = false
                        onEnqueue(mode)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.library_add_to_playlist)) },
                onClick = {
                    expanded = false
                    onAddToPlaylist()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.library_edit_track)) },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
        }
    }
}

private fun EnqueueMode.labelRes(): Int =
    when (this) {
        EnqueueMode.PLAY_NEXT -> R.string.library_play_next
        EnqueueMode.APPEND -> R.string.library_add_to_queue
    }
