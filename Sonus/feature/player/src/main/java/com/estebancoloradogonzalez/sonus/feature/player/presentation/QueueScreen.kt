package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.feature.player.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Queue screen (US-021): every track in the order it plays, with the current one highlighted, and a button to remove
 * each of them. The notice of a removal replaces the previous one. With two or more, each track has a control to drag
 * it to another place (US-022), and the same move as actions of the screen reader. [notices] are shared with the
 * other screens, so the ones about playback are seen here too (US-029).
 */
@Composable
fun QueueScreen(
    onNavigateBack: () -> Unit,
    notices: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: QueueViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val view = LocalView.current

    LaunchedEffect(viewModel, context, view, notices) {
        var notice: Job? = null
        viewModel.events.collect { event ->
            when (event) {
                QueueUiEvent.TrackRemoved -> {
                    notice?.cancel()
                    notice = launch { notices.showLatest(context.getString(R.string.queue_removed)) }
                }
                is QueueUiEvent.TrackMoved ->
                    view.announceForAccessibility(context.getString(R.string.queue_moved, event.place, event.total))
            }
        }
    }

    // Leaving the screen, also to rotate it, or the app leaves the track being dragged where it was.
    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.onDragCancel() }
    }

    QueueScaffold(
        uiState = uiState,
        notices = notices,
        actions = remember(viewModel) { QueueActions(viewModel) },
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

/** What the Listener can do with the tracks of the list. */
private class QueueActions(viewModel: QueueViewModel) {
    val onRemove: (Long) -> Unit = viewModel::onRemove
    val onDragStart: (Long) -> Unit = viewModel::onDragStart
    val onDragMove: (Int) -> Unit = viewModel::onDragMove
    val onDrop: () -> Unit = viewModel::onDrop
    val onDragCancel: () -> Unit = viewModel::onDragCancel
    val onMove: (Long, Int) -> Unit = viewModel::onMove
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueScaffold(
    uiState: QueueUiState,
    notices: SnackbarHostState,
    actions: QueueActions,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backLabel = stringResource(R.string.queue_back)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(notices) },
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
                else -> QueueList(tracks = tracks, uiState = uiState, actions = actions)
            }
        }
    }
}

@Composable
private fun QueueList(
    tracks: List<QueueTrackView>,
    uiState: QueueUiState,
    actions: QueueActions,
) {
    // Only the first composition uses the index: from then on the list only moves when a track is held at its edge.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = uiState.currentIndex)
    val dragState = remember(listState) { QueueDragState(listState) }
    KeepScroll(listState, tracks)
    ScrollAtEdges(dragState, uiState.draggedQueueItemId, actions.onDragMove)
    LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
        itemsIndexed(tracks, key = { _, track -> track.queueItemId }) { place, track ->
            val isDragged = track.queueItemId == uiState.draggedQueueItemId
            val isDragging = uiState.draggedQueueItemId != null
            // The others make room for it.
            val placement = if (isDragging && !isDragged) Modifier.animateItem() else Modifier
            Column(modifier = placement.dragged(isDragged, dragState)) {
                QueueRow(
                    track = track,
                    isCurrent = track.queueItemId == uiState.currentQueueItemId,
                    onRemove = { actions.onRemove(track.queueItemId) },
                    modifier = Modifier.moveActions(track.queueItemId, place, tracks.lastIndex, actions.onMove),
                    dragHandle =
                        if (tracks.size > 1) {
                            { DragHandle(track.queueItemId, isDragging, dragState, actions) }
                        } else {
                            null
                        },
                )
                HorizontalDivider()
            }
            if (isDragged) {
                KeepComposed()
            }
        }
    }
}

/** The same moves for the screen reader, one place at a time. */
@Composable
private fun Modifier.moveActions(
    queueItemId: Long,
    place: Int,
    lastPlace: Int,
    onMove: (Long, Int) -> Unit,
): Modifier {
    val upLabel = stringResource(R.string.queue_move_up)
    val downLabel = stringResource(R.string.queue_move_down)
    return semantics {
        customActions =
            listOfNotNull(
                CustomAccessibilityAction(upLabel) {
                    onMove(queueItemId, -1)
                    true
                }.takeIf { place > 0 },
                CustomAccessibilityAction(downLabel) {
                    onMove(queueItemId, 1)
                    true
                }.takeIf { place < lastPlace },
            )
    }
}

/** Dragging starts here as soon as the finger moves; the rest of the row scrolls the list. */
@Composable
private fun DragHandle(
    queueItemId: Long,
    isDragging: Boolean,
    dragState: QueueDragState,
    actions: QueueActions,
) {
    val isAnyDragged by rememberUpdatedState(isDragging)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(DRAG_HANDLE_SIZE)
                .pointerInput(queueItemId, dragState, actions) {
                    // Another finger may be on another control: only the row picked up answers.
                    detectVerticalDragGestures(
                        onDragStart = {
                            if (!isAnyDragged) {
                                dragState.start(queueItemId)
                                actions.onDragStart(queueItemId)
                            }
                        },
                        onDragEnd = { if (dragState.queueItemId == queueItemId) actions.onDrop() },
                        onDragCancel = { if (dragState.queueItemId == queueItemId) actions.onDragCancel() },
                        onVerticalDrag = { change, deltaPx ->
                            change.consume()
                            if (dragState.queueItemId == queueItemId) {
                                dragState.dragBy(deltaPx)
                                actions.onDragMove(dragState.place)
                            }
                        },
                    )
                },
    ) {
        Glyph(text = stringResource(R.string.queue_glyph_move))
    }
}

@Composable
private fun QueueRow(
    track: QueueTrackView,
    isCurrent: Boolean,
    onRemove: () -> Unit,
    dragHandle: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val title = track.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.player_no_title)
    val removeLabel = stringResource(R.string.queue_remove, title)
    val containerColor =
        if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ListItem(
        modifier = modifier,
        colors = ListItemDefaults.colors(containerColor = containerColor),
        leadingContent = dragHandle,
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

private val DRAG_HANDLE_SIZE = 48.dp
