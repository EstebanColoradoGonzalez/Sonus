package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.feature.library.R
import kotlinx.coroutines.flow.collectLatest

/**
 * Form that corrects the tags, the type and the artwork of a track (US-031, US-043). [onClose] leaves it, with the
 * notice to show in the library, or `null` when there is nothing to tell.
 */
@Composable
fun EditTrackScreen(
    onClose: (notice: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditTrackViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val currentOnClose by rememberUpdatedState(onClose)

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel, context) {
        viewModel.events.collectLatest { event ->
            when (event) {
                EditTrackUiEvent.Close -> currentOnClose(null)
                EditTrackUiEvent.Saved -> currentOnClose(context.getString(R.string.edit_track_saved))
                EditTrackUiEvent.TrackMissing -> currentOnClose(context.getString(R.string.library_track_missing))
                EditTrackUiEvent.ImageUnreadable ->
                    snackbarHostState.showSnackbar(context.getString(R.string.artwork_unreadable))
            }
        }
    }

    BackHandler { viewModel.onCommand(EditTrackCommand.Leave) }

    EditTrackScaffold(uiState, snackbarHostState, viewModel::onCommand, modifier)
    if (uiState.isAskingToDiscard) {
        DiscardDialog(onCommand = viewModel::onCommand)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTrackScaffold(
    uiState: EditTrackUiState,
    snackbarHostState: SnackbarHostState,
    onCommand: (EditTrackCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backLabel = stringResource(R.string.library_back)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.edit_track_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = { onCommand(EditTrackCommand.Leave) },
                        enabled = !uiState.isSaving,
                        modifier = Modifier.semantics { contentDescription = backLabel },
                    ) {
                        Text(
                            text = stringResource(R.string.edit_track_glyph_back),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { onCommand(EditTrackCommand.Save) }, enabled = uiState.canSave) {
                        val label = if (uiState.isSaving) R.string.edit_track_saving else R.string.edit_track_save
                        Text(text = stringResource(label))
                    }
                },
            )
        },
    ) { innerPadding ->
        val bodyModifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        if (uiState.edited == null) {
            Box(modifier = bodyModifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            EditTrackFields(uiState = uiState, onCommand = onCommand, modifier = bodyModifier)
        }
    }
}

@Composable
private fun DiscardDialog(onCommand: (EditTrackCommand) -> Unit) {
    AlertDialog(
        onDismissRequest = { onCommand(EditTrackCommand.KeepEditing) },
        title = { Text(text = stringResource(R.string.edit_track_discard_title)) },
        confirmButton = {
            TextButton(onClick = { onCommand(EditTrackCommand.Discard) }) {
                Text(text = stringResource(R.string.edit_track_discard))
            }
        },
        dismissButton = {
            TextButton(onClick = { onCommand(EditTrackCommand.KeepEditing) }) {
                Text(text = stringResource(R.string.edit_track_keep_editing))
            }
        },
    )
}
