package com.estebancoloradogonzalez.sonus.core.ui.drag

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.estebancoloradogonzalez.sonus.core.ui.R

/** The same moves for the screen reader, one place at a time. The row is at [place] of a list up to [lastPlace]. */
@Composable
fun Modifier.moveActions(
    itemId: Long,
    place: Int,
    lastPlace: Int,
    onMove: (Long, Int) -> Unit,
): Modifier {
    val upLabel = stringResource(R.string.drag_move_up)
    val downLabel = stringResource(R.string.drag_move_down)
    return semantics {
        customActions =
            listOfNotNull(
                CustomAccessibilityAction(upLabel) {
                    onMove(itemId, -1)
                    true
                }.takeIf { place > 0 },
                CustomAccessibilityAction(downLabel) {
                    onMove(itemId, 1)
                    true
                }.takeIf { place < lastPlace },
            )
    }
}
