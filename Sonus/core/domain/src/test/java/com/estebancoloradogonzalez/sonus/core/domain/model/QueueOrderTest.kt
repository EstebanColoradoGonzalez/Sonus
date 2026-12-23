package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import kotlin.random.Random

/** Queue positions are zero-based: P1 is 0 and P5 is 4. */
class QueueOrderTest {
    @Test
    fun `starts at the given track and visits every other one once when shuffled`() {
        // Arrange
        val random = Random(SEED)

        // Act
        val orders = List(20) { QueueOrder.shuffled(size = 5, first = 2, random).positions }

        // Assert
        assertThat(orders.map { it.first() }.toSet()).containsExactly(2)
        assertThat(orders.map { it.sorted() }.toSet()).containsExactly(listOf(0, 1, 2, 3, 4))
        assertThat(orders.toSet().size).isGreaterThan(1)
    }

    @Test
    fun `keeps the only track when a queue of one is shuffled`() {
        // Arrange
        val random = Random(SEED)

        // Act
        val order = QueueOrder.shuffled(size = 1, first = 0, random)

        // Assert
        assertThat(order).isEqualTo(QueueOrder.sequential(1))
    }

    @Test
    fun `lists what surrounds a track when asked in both directions`() {
        // Arrange
        val order = QueueOrder(listOf(2, 4, 0, 3, 1))

        // Act
        val surroundings = listOf(order.before(0), order.after(0))

        // Assert
        assertThat(surroundings).containsExactly(listOf(4, 2), listOf(3, 1)).inOrder()
    }

    private companion object {
        const val SEED = 19
    }
}
