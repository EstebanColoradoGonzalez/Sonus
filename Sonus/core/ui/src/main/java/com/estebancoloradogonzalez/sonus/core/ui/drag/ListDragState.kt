package com.estebancoloradogonzalez.sonus.core.ui.drag

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Where the finger holds the dragged row of a list, in pixels. What the drag means belongs to the
 * `ViewModel` of the screen. The keys of the rows of [listState] are the ids of their items.
 */
@Stable
class ListDragState(
    private val listState: LazyListState,
) {
    /** The last row picked up. */
    var itemId: Long? = null
        private set
    private var held by mutableStateOf(RowBounds(index = 0, top = 0f, size = 0f))

    /** Place of the list where the row would be left. */
    val place: Int
        get() = placeOf(held.copy(index = rowOf(itemId)?.index ?: held.index), rows())

    fun start(itemId: Long) {
        rowOf(itemId)?.let { row ->
            this.itemId = itemId
            held = row.toBounds()
        }
    }

    fun dragBy(deltaPx: Float) {
        held = held.copy(top = held.top + deltaPx)
    }

    /** How far the dragged row must be drawn from where the list lays it out. */
    fun translationPx(): Float = rowOf(itemId)?.let { held.top - it.toBounds().top } ?: 0f

    /** Scrolls the list if the row is held at one of its edges. Returns whether it moved. */
    fun scroll(maxDeltaPx: Float): Boolean {
        rowOf(itemId)?.let { held = held.copy(index = it.index) }
        val viewportSize = listState.layoutInfo.run { viewportEndOffset - viewportStartOffset }.toFloat()
        val deltaPx = scrollSpeedOf(held, viewportSize) * maxDeltaPx
        return deltaPx != 0f && listState.dispatchRawDelta(deltaPx) != 0f
    }

    private fun rows(): List<RowBounds> = listState.layoutInfo.visibleItemsInfo.map { it.toBounds() }

    private fun rowOf(itemId: Long?): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemId }

    private fun LazyListItemInfo.toBounds(): RowBounds =
        RowBounds(index, (offset - listState.layoutInfo.viewportStartOffset).toFloat(), size.toFloat())
}
