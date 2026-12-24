package com.estebancoloradogonzalez.sonus.core.ui.drag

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

private const val NANOS_PER_SECOND = 1_000_000_000f

/** Distance per second at which the list scrolls at most while an item is held at its edge. */
private val MAX_SCROLL_SPEED = 1_500.dp
private val DRAGGED_ELEVATION = 8.dp

/**
 * Rows have keys, and with them the list would follow its first row when the order of [ids] changes. With
 * [onlyWhenReordered] it still follows it when an item enters or leaves.
 */
@Composable
fun KeepScroll(
    listState: LazyListState,
    ids: List<Long>,
    onlyWhenReordered: Boolean = false,
) {
    val laidOutIds = remember { mutableStateOf(ids) }
    SideEffect {
        val previousIds = laidOutIds.value
        laidOutIds.value = ids
        if (previousIds != ids && (!onlyWhenReordered || previousIds.toSet() == ids.toSet())) {
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }
}

/** While an item is dragged, scrolls the list if it is held at one of the edges. */
@Composable
fun ScrollAtEdges(
    dragState: ListDragState,
    draggedItemId: Long?,
    onDragMove: (Int) -> Unit,
) {
    val maxSpeedPx = with(LocalDensity.current) { MAX_SCROLL_SPEED.toPx() }
    LaunchedEffect(dragState, draggedItemId, maxSpeedPx) {
        if (draggedItemId == null) {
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
fun KeepComposed() {
    val container = LocalPinnableContainer.current
    DisposableEffect(container) {
        val handle = container?.pin()
        onDispose { handle?.release() }
    }
}

/** Draws the row under the finger, raised over the others, when it [isDragged]. */
fun Modifier.dragged(
    isDragged: Boolean,
    dragState: ListDragState,
): Modifier =
    if (isDragged) {
        zIndex(1f).graphicsLayer {
            translationY = dragState.translationPx()
            shadowElevation = DRAGGED_ELEVATION.toPx()
        }
    } else {
        this
    }
