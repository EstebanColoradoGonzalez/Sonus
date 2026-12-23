package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Where the finger holds the dragged row of the queue, in pixels. What the drag means for the queue belongs to
 * [QueueViewModel]. The keys of the rows of [listState] are their `queueItemId`.
 */
@Stable
internal class QueueDragState(
    private val listState: LazyListState,
) {
    /** The last row picked up. */
    var queueItemId: Long? = null
        private set
    private var held by mutableStateOf(RowBounds(index = 0, top = 0f, size = 0f))

    /** Place of the list where the row would be left. */
    val place: Int
        get() = placeOf(held.copy(index = rowOf(queueItemId)?.index ?: held.index), rows())

    fun start(queueItemId: Long) {
        rowOf(queueItemId)?.let { row ->
            this.queueItemId = queueItemId
            held = row.toBounds()
        }
    }

    fun dragBy(deltaPx: Float) {
        held = held.copy(top = held.top + deltaPx)
    }

    /** How far the dragged row must be drawn from where the list lays it out. */
    fun translationPx(): Float = rowOf(queueItemId)?.let { held.top - it.toBounds().top } ?: 0f

    /** Scrolls the list if the row is held at one of its edges. Returns whether it moved. */
    fun scroll(maxDeltaPx: Float): Boolean {
        rowOf(queueItemId)?.let { held = held.copy(index = it.index) }
        val viewportSize = listState.layoutInfo.run { viewportEndOffset - viewportStartOffset }.toFloat()
        val deltaPx = scrollSpeedOf(held, viewportSize) * maxDeltaPx
        return deltaPx != 0f && listState.dispatchRawDelta(deltaPx) != 0f
    }

    private fun rows(): List<RowBounds> = listState.layoutInfo.visibleItemsInfo.map { it.toBounds() }

    private fun rowOf(queueItemId: Long?): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == queueItemId }

    private fun LazyListItemInfo.toBounds(): RowBounds =
        RowBounds(index, (offset - listState.layoutInfo.viewportStartOffset).toFloat(), size.toFloat())
}
