package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.CreatePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RemoveFromPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RenamePlaylistViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach

/** Events of the library and of what is done with its playlists, in a single flow. */
@Composable
internal fun rememberLibraryEvents(
    library: LibraryViewModel,
    create: CreatePlaylistViewModel,
    rename: RenamePlaylistViewModel,
    add: AddToPlaylistViewModel,
    remove: RemoveFromPlaylistViewModel,
): Flow<LibraryUiEvent> =
    remember(library, create, rename, add, remove) {
        // A playlist created to add a track to it ends that too, so both dialogs close (US-034 Scenario 3).
        val created = create.events.onEach { add.onCommand(AddToPlaylistCommand.Close) }
        merge(library.events, created, rename.events, add.events, remove.events)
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
    LaunchedEffect(events, context) {
        events.collectLatest { event ->
            if (event is LibraryUiEvent.PlaylistSaved) {
                onPlaylistSaved(event.playlist)
            }
            when (val message = event.message(context)) {
                null -> onNavigateToPlayer()
                else -> snackbarHostState.showSnackbar(message)
            }
        }
    }
}
