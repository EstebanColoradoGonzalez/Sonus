package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import com.estebancoloradogonzalez.sonus.core.ui.drag.DragActions
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.PlaylistDragState
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.ReorderPlaylistViewModel

/** How the playlist on screen is reordered: whether it [isAvailable], the move in progress and what starts one. */
internal data class PlaylistReorder(
    val isAvailable: Boolean,
    val move: PlaylistDragState?,
    val actions: DragActions,
)

/** Tells the [viewModel] which list can be reordered, [playlist], and gives back how. */
@Composable
internal fun rememberPlaylistReorder(
    viewModel: ReorderPlaylistViewModel,
    playlist: LibraryContent.PlaylistTracks?,
): PlaylistReorder {
    val move by viewModel.drag.collectAsState()
    LaunchedEffect(viewModel, playlist) { viewModel.onListShown(playlist) }
    // Leaving the screen, also to rotate it, or the app leaves the track being dragged where it was.
    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.onDragCancel() }
    }
    return PlaylistReorder(isAvailable = playlist != null, move, viewModel)
}
