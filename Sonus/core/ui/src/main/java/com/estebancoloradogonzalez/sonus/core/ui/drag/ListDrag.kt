package com.estebancoloradogonzalez.sonus.core.ui.drag

/**
 * An item being taken to another place of a list: [itemId] would be left at [place] of the list, which was [initialIds]
 * when it was picked up. [isDropped] tells that it was already left there and is being saved.
 */
data class ListDrag(
    val itemId: Long,
    val initialIds: List<Long>,
    val place: Int,
    val isDropped: Boolean = false,
) {
    /** The whole list with the item in its new place. */
    val orderedIds: List<Long>
        get() = (initialIds - itemId).toMutableList().apply { add(place, itemId) }

    /** The same drag over another [place], or over the end of the list that is closest to it. */
    fun movedTo(place: Int): ListDrag = copy(place = place.coerceIn(initialIds.indices))

    /** [items] as they would be left. */
    fun <T> arrange(
        items: List<T>,
        idOf: (T) -> Long,
    ): List<T> {
        val itemsById = items.associateBy(idOf)
        return orderedIds.mapNotNull(itemsById::get)
    }

    companion object {
        /** The item just picked up from the list of [ids], or `null` when it is not in it. */
        fun of(
            itemId: Long,
            ids: List<Long>,
        ): ListDrag? = ids.indexOf(itemId).takeIf { it >= 0 }?.let { ListDrag(itemId, ids, it) }
    }
}
