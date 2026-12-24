package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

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
