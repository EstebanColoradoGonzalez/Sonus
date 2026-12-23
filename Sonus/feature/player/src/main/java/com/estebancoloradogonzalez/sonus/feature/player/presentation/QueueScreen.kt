package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.feature.player.R
import kotlinx.coroutines.flow.collectLatest

/**
 * Queue screen (US-021): every track in the order it plays, with the current one highlighted, and a button to remove
 * each of them. The notice of a removal replaces the previous one.
 */
@Composable
fun QueueScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QueueViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel, context) {
        viewModel.events.collectLatest { event ->
            when (event) {
                QueueUiEvent.TrackRemoved -> snackbarHostState.showSnackbar(context.getString(R.string.queue_removed))
            }
        }
    }

    QueueScaffold(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRemove = viewModel::onRemove,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueScaffold(
    uiState: QueueUiState,
    snackbarHostState: SnackbarHostState,
    onRemove: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backLabel = stringResource(R.string.queue_back)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.queue_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.semantics { contentDescription = backLabel },
                    ) {
                        Glyph(text = stringResource(R.string.queue_glyph_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            val tracks = uiState.tracks
            when {
                tracks == null -> Unit
                tracks.isEmpty() ->
                    Text(
                        text = stringResource(R.string.queue_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.align(Alignment.Center),
                    )
                else -> QueueList(tracks = tracks, uiState = uiState, onRemove = onRemove)
            }
        }
    }
}

@Composable
private fun QueueList(
    tracks: List<QueueTrackView>,
    uiState: QueueUiState,
    onRemove: (Long) -> Unit,
) {
    // Only the first composition uses the index: from then on the list never moves by itself.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = uiState.currentIndex)
    LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
        // Without keys on purpose: with them, the list would follow its first row when the order changes.
        items(tracks) { track ->
            QueueRow(
                track = track,
                isCurrent = track.queueItemId == uiState.currentQueueItemId,
                onRemove = { onRemove(track.queueItemId) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun QueueRow(
    track: QueueTrackView,
    isCurrent: Boolean,
    onRemove: () -> Unit,
) {
    val title = track.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.player_no_title)
    val removeLabel = stringResource(R.string.queue_remove, title)
    val containerColor =
        if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ListItem(
        colors = ListItemDefaults.colors(containerColor = containerColor),
        headlineContent = { Text(text = title) },
        supportingContent = { Text(text = rowDetail(track, isCurrent)) },
        trailingContent = {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.semantics { contentDescription = removeLabel },
            ) {
                Glyph(text = stringResource(R.string.queue_glyph_remove))
            }
        },
    )
}

/** Symbol of a button, which already announces what it means. */
@Composable
private fun Glyph(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

@Composable
private fun rowDetail(
    track: QueueTrackView,
    isCurrent: Boolean,
): String =
    listOfNotNull(
        track.artistName.ifBlank { stringResource(R.string.player_no_artist) },
        stringResource(R.string.queue_current).takeIf { isCurrent },
        stringResource(R.string.queue_unplayable).takeIf { track.availability != TrackAvailability.AVAILABLE },
    ).joinToString(separator = " · ")
