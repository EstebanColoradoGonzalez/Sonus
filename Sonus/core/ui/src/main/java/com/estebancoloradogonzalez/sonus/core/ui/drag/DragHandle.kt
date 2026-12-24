package com.estebancoloradogonzalez.sonus.core.ui.drag

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.ui.R

private val DRAG_HANDLE_SIZE = 48.dp

/**
 * Dragging starts here as soon as the finger moves; the rest of the row scrolls the list. It is ignored while
 * [isBlocked]. The screen reader does not announce it, as it has [moveActions].
 */
@Composable
fun DragHandle(
    itemId: Long,
    isBlocked: Boolean,
    dragState: ListDragState,
    actions: DragActions,
) {
    val isIgnored by rememberUpdatedState(isBlocked)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(DRAG_HANDLE_SIZE)
                .pointerInput(itemId, dragState, actions) {
                    // Another finger may be on another control: only the row picked up answers.
                    detectVerticalDragGestures(
                        onDragStart = {
                            if (!isIgnored) {
                                dragState.start(itemId)
                                actions.onDragStart(itemId)
                            }
                        },
                        onDragEnd = { if (dragState.itemId == itemId) actions.onDrop() },
                        onDragCancel = { if (dragState.itemId == itemId) actions.onDragCancel() },
                        onVerticalDrag = { change, deltaPx ->
                            change.consume()
                            if (dragState.itemId == itemId) {
                                dragState.dragBy(deltaPx)
                                actions.onDragMove(dragState.place)
                            }
                        },
                    )
                },
    ) {
        Text(
            text = stringResource(R.string.drag_glyph_move),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
