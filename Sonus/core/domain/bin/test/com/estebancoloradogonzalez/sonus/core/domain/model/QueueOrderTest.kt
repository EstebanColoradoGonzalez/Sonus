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

    @Test
    fun `places a track in both orders when it is added`() {
        // Arrange
        val original = QueueOrder.sequential(5)
        val shuffled = QueueOrder(listOf(2, 4, 0, 3, 1))

        // Act
        val insertions =
            listOf(
                original.inserting(current = 1, EnqueueMode.PLAY_NEXT),
                original.inserting(current = 1, EnqueueMode.APPEND),
                shuffled.inserting(current = 4, EnqueueMode.PLAY_NEXT),
                shuffled.inserting(current = 4, EnqueueMode.APPEND),
                shuffled.inserting(current = 0, EnqueueMode.PLAY_NEXT),
            )

        // Assert
        assertThat(insertions)
            .containsExactly(
                QueueInsertion(index = 2, QueueOrder.sequential(6)),
                QueueInsertion(index = 5, QueueOrder.sequential(6)),
                QueueInsertion(index = 5, QueueOrder(listOf(2, 4, 5, 0, 3, 1))),
                QueueInsertion(index = 5, QueueOrder(listOf(2, 4, 0, 3, 1, 5))),
                QueueInsertion(index = 1, QueueOrder(listOf(3, 5, 0, 1, 4, 2))),
            ).inOrder()
    }

    @Test
    fun `moves only the tracks after the new one when they are relocated`() {
        // Arrange
        val insertion = QueueOrder.sequential(3).inserting(current = 0, EnqueueMode.PLAY_NEXT)

        // Act
        val relocated = listOf(0, 1, 2).map(insertion::relocate)

        // Assert
        assertThat(relocated).containsExactly(0, 2, 3).inOrder()
    }

    @Test
    fun `takes a track out of both orders when it is removed`() {
        // Arrange
        val shuffled = QueueOrder(listOf(2, 4, 0, 3, 1))

        // Act
        val removals = listOf(shuffled.removing(0), shuffled.removing(4))

        // Assert
        assertThat(removals)
            .containsExactly(
                QueueRemoval(index = 0, QueueOrder(listOf(1, 3, 2, 0))),
                QueueRemoval(index = 4, QueueOrder(listOf(2, 0, 3, 1))),
            ).inOrder()
    }

    @Test
    fun `moves only the tracks after the removed one when they are relocated`() {
        // Arrange
        val removal = QueueOrder.sequential(3).removing(1)

        // Act
        val relocated = listOf(0, 1, 2).map(removal::relocate)

        // Assert
        assertThat(relocated).containsExactly(0, null, 1).inOrder()
    }

    @Test
    fun `moves the track in the original order when shuffle is off`() {
        // Arrange
        val order = QueueOrder.sequential(5)

        // Act
        val moves =
            listOf(
                order.moving(index = 4, successor = 2, isShuffled = false),
                order.moving(index = 1, successor = 4, isShuffled = false),
                order.moving(index = 2, successor = null, isShuffled = false),
            )

        // Assert
        assertThat(moves)
            .containsExactly(QueueMove(4, 2, order), QueueMove(1, 3, order), QueueMove(2, 4, order))
            .inOrder()
        assertThat(moves.map { move -> (0..4).map(move::relocate) })
            .containsExactly(listOf(0, 1, 3, 4, 2), listOf(0, 3, 1, 2, 4), listOf(0, 1, 4, 2, 3))
            .inOrder()
    }

    @Test
    fun `moves the track only in the order it plays when shuffle is on`() {
        // Arrange
        val order = QueueOrder(listOf(2, 4, 0, 3, 1))

        // Act
        val move = order.moving(index = 1, successor = 0, isShuffled = true)

        // Assert
        assertThat(move.order.positions).containsExactly(2, 4, 1, 0, 3).inOrder()
        assertThat((0..4).map(move::relocate)).containsExactly(0, 1, 2, 3, 4).inOrder()
    }

    private companion object {
        const val SEED = 19
    }
}
