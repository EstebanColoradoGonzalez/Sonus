package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView

private const val NANOS_PER_SECOND = 1_000_000_000f

/** Distance per second at which the list scrolls at most while a track is held at its edge. */
private val MAX_SCROLL_SPEED = 1_500.dp
private val DRAGGED_ELEVATION = 8.dp

/** Rows have keys, and with them the list would follow its first row when the order of [tracks] changes. */
@Composable
internal fun KeepScroll(
    listState: LazyListState,
    tracks: List<QueueTrackView>,
) {
    val ids = remember(tracks) { tracks.map { it.queueItemId } }
    val laidOutIds = remember { mutableStateOf(ids) }
    SideEffect {
        if (laidOutIds.value != ids) {
            laidOutIds.value = ids
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }
}

/** While a track is dragged, scrolls the list if it is held at one of the edges. */
@Composable
internal fun ScrollAtEdges(
    dragState: QueueDragState,
    draggedQueueItemId: Long?,
    onDragMove: (Int) -> Unit,
) {
    val maxSpeedPx = with(LocalDensity.current) { MAX_SCROLL_SPEED.toPx() }
    LaunchedEffect(dragState, draggedQueueItemId, maxSpeedPx) {
        if (draggedQueueItemId == null) {
            return@LaunchedEffect
        }
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val elapsedSeconds = (frameNanos - lastFrameNanos) / NANOS_PER_SECOND
            lastFrameNanos = frameNanos
            if (dragState.scroll(maxSpeedPx * elapsedSeconds)) {
                onDragMove(dragState.place)
            }
        }
    }
}

/** Keeps the row that calls it, and so its gesture, even if the list scrolls past it. */
@Composable
internal fun KeepComposed() {
    val container = LocalPinnableContainer.current
    DisposableEffect(container) {
        val handle = container?.pin()
        onDispose { handle?.release() }
    }
}

/** Draws the row under the finger, raised over the others, when it [isDragged]. */
internal fun Modifier.dragged(
    isDragged: Boolean,
    dragState: QueueDragState,
): Modifier =
    if (isDragged) {
        zIndex(1f).graphicsLayer {
            translationY = dragState.translationPx()
            shadowElevation = DRAGGED_ELEVATION.toPx()
        }
    } else {
        this
    }
