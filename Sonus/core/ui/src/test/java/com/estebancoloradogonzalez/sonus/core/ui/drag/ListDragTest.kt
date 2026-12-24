package com.estebancoloradogonzalez.sonus.core.ui.drag

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ListDragTest {
    private val ids = listOf(1L, 2L, 3L, 4L)

    private fun dragOf(itemId: Long) = ListDrag.of(itemId, ids)!!

    @Test
    fun `keeps the order of the others when an item is taken to another place`() {
        // Arrange (US-036 QA-01)
        val moves = listOf(4L to 0, 1L to 3, 2L to 2)

        // Act
        val orders = moves.map { (id, place) -> dragOf(id).movedTo(place).orderedIds }

        // Assert
        assertThat(orders)
            .containsExactly(listOf(4L, 1L, 2L, 3L), listOf(2L, 3L, 4L, 1L), listOf(1L, 3L, 2L, 4L))
            .inOrder()
    }

    @Test
    fun `leaves the item at the end of the list when it is taken beyond it`() {
        // Arrange (US-036 QA-17)
        val places = listOf(-3, 9)

        // Act
        val moved = places.map { dragOf(2).movedTo(it).place }

        // Assert
        assertThat(moved).containsExactly(0, 3).inOrder()
    }

    @Test
    fun `keeps the initial order when the item is back in its place`() {
        // Arrange (US-036 QA-04)
        val drag = dragOf(2).movedTo(3)

        // Act
        val order = drag.movedTo(1).orderedIds

        // Assert
        assertThat(order).isEqualTo(ids)
    }

    @Test
    fun `shows the items as they are now when they are arranged`() {
        // Arrange (US-036 QA-09)
        val items = listOf("1 new", "2", "3", "4")

        // Act
        val arranged = dragOf(4).movedTo(0).arrange(items) { it.take(1).toLong() }

        // Assert
        assertThat(arranged).containsExactly("4", "1 new", "2", "3").inOrder()
    }

    @Test
    fun `picks up nothing when the item is not in the list`() {
        // Arrange
        val absentId = 9L

        // Act
        val drag = ListDrag.of(absentId, ids)

        // Assert
        assertThat(drag).isNull()
    }
}
