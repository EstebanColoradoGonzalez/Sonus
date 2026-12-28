package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork.AlbumArtworkViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.delete.DeleteFileViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.CreatePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.DeletePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RemoveFromPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RenamePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.ReorderPlaylistViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach

/** Events of the library and of what is done with its playlists and files, in a single flow. */
@Composable
@Suppress("LongParameterList") // One for each thing that can be done from the library.
internal fun rememberLibraryEvents(
    library: LibraryViewModel,
    create: CreatePlaylistViewModel,
    rename: RenamePlaylistViewModel,
    delete: DeletePlaylistViewModel,
    add: AddToPlaylistViewModel,
    remove: RemoveFromPlaylistViewModel,
    reorder: ReorderPlaylistViewModel,
    deleteFile: DeleteFileViewModel,
    albumArtwork: AlbumArtworkViewModel,
): Flow<LibraryUiEvent> =
    remember(library, create, rename, delete, add, remove, reorder, deleteFile, albumArtwork) {
        // A playlist created to add a track to it ends that too, so both dialogs close (US-034 Scenario 3).
        val created = create.events.onEach { add.onCommand(AddToPlaylistCommand.Close) }
        merge(
            library.events,
            created,
            rename.events,
            delete.events,
            add.events,
            remove.events,
            reorder.events,
            deleteFile.events,
            albumArtwork.events,
        )
    }

/** Answers the [events] of the library and its dialogs. The latest one dismisses the notice still on screen. */
@Composable
internal fun LibraryEventsEffect(
    events: Flow<LibraryUiEvent>,
    snackbarHostState: SnackbarHostState,
    onNavigateToPlayer: () -> Unit,
    onPlaylistSaved: (PlaylistView) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    LaunchedEffect(events, context, view) {
        events.collectLatest { event ->
            if (event is LibraryUiEvent.PlaylistSaved) {
                onPlaylistSaved(event.playlist)
            }
            val message = event.message(context)
            when {
                message == null -> onNavigateToPlayer()
                event is LibraryUiEvent.TrackMoved -> view.announceForAccessibility(message)
                else -> snackbarHostState.showSnackbar(message)
            }
        }
    }
}
