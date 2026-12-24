package com.estebancoloradogonzalez.sonus.core.ui.drag

/** What the Listener does with the items of a list that can be reordered. */
interface DragActions {
    fun onDragStart(itemId: Long)

    /** The dragged item is over that place of the list. */
    fun onDragMove(place: Int)

    fun onDrop()

    fun onDragCancel()

    /** Moves the item by [step] places without dragging it. */
    fun onMove(
        itemId: Long,
        step: Int,
    )
}
