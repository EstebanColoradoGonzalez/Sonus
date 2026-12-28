package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import kotlin.math.abs

/** How far the list itself looks for its first row when others come in or go out before it. */
private const val OWN_REACH = 100

/**
 * State of a list whose first visible row stays in its place when the library changes (US-044 Scenario 4). The list
 * already does it by the [keys] of its rows, but only when few of them come in or go out at once. With another [order]
 * the rows are not followed.
 */
@Composable
internal fun rememberAnchoredListState(
    keys: List<Long>,
    order: ContentOrder,
): LazyListState {
    val listState = rememberLazyListState()
    val shown = remember { ShownRows(keys, order) }
    SideEffect {
        if (shown.keys !== keys) {
            val first = listState.firstVisibleItemIndex
            val target = if (shown.order == order) anchoredIndex(shown.keys, keys, first) else null
            if (target != null && abs(target - first) > OWN_REACH) {
                listState.requestScrollToItem(target, listState.firstVisibleItemScrollOffset)
            }
            shown.keys = keys
            shown.order = order
        }
    }
    return listState
}

/**
 * Where the row that was the [first] visible one of [before] is [after] the change. If it is gone, where the next one
 * that is left is; or `null` when none is.
 */
internal fun anchoredIndex(
    before: List<Long>,
    after: List<Long>,
    first: Int,
): Int? {
    val places = after.withIndex().associate { (place, key) -> key to place }
    return before.drop(first).firstNotNullOfOrNull(places::get)
}

/** What the list showed the last time it was drawn. Nothing is drawn because it changes. */
private class ShownRows(
    var keys: List<Long>,
    var order: ContentOrder,
)
