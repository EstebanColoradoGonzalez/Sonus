package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** `resolveSkips` and `resolveResume` over a random order (US-019). Queue positions are zero-based: P1 is 0. */
class SkipResolutionShuffleTest {
    private fun moved(index: Int) = SkipResolution.PlayTrack(index, fromStart = false)

    private fun restarted(index: Int) = SkipResolution.PlayTrack(index, fromStart = true)

    private fun playable(except: Set<Int>) = List(QUEUE_SIZE) { it !in except }

    @Nested
    inner class OpenQueue {
        private fun skip(
            index: Int,
            direction: SkipDirection,
            mode: RepeatMode = RepeatMode.OFF,
            unplayable: Set<Int> = emptySet(),
        ) = resolveSkips(SkipOrigin(index, positionMs = 2_000), listOf(direction), playable(unplayable), mode, ORDER_X)

        @Test
        fun `follows the random order when skipping`() {
            // Arrange
            val fifth = 4
            val first = 0

            // Act
            val resolutions =
                listOf(
                    skip(fifth, NEXT),
                    skip(first, PREVIOUS),
                    skip(fifth, NEXT, RepeatMode.ONE),
                )

            // Assert
            assertThat(resolutions).containsExactly(moved(0), moved(4), moved(0)).inOrder()
        }

        @Test
        fun `stops at the edges of the random order when the queue does not repeat`() {
            // Arrange
            val firstOfTheOrder = 2
            val lastOfTheOrder = 1

            // Act
            val resolutions = listOf(skip(firstOfTheOrder, PREVIOUS), skip(lastOfTheOrder, NEXT))

            // Assert
            assertThat(resolutions).containsExactly(restarted(2), SkipResolution.EndQueue(1)).inOrder()
        }

        @Test
        fun `crosses the edges of the random order when the whole queue repeats`() {
            // Arrange
            val firstOfTheOrder = 2
            val lastOfTheOrder = 1

            // Act
            val resolutions =
                listOf(
                    skip(firstOfTheOrder, PREVIOUS, RepeatMode.ALL),
                    skip(lastOfTheOrder, NEXT, RepeatMode.ALL),
                )

            // Assert
            assertThat(resolutions).containsExactly(moved(1), moved(2)).inOrder()
        }

        @Test
        fun `passes over an unplayable track in the random order when skipping`() {
            // Arrange
            val unplayable = setOf(4)

            // Act
            val resolution = skip(index = 2, NEXT, unplayable = unplayable)

            // Assert
            assertThat(resolution).isEqualTo(moved(0))
        }
    }

    @Nested
    inner class EndedQueue {
        private fun leave(
            index: Int,
            direction: SkipDirection,
            order: QueueOrder,
            mode: RepeatMode = RepeatMode.OFF,
            unplayable: Set<Int> = emptySet(),
        ) = resolveSkips(
            SkipOrigin(index, positionMs = 0, isQueueEnded = true),
            listOf(direction),
            playable(unplayable),
            mode,
            order,
        )

        @Test
        fun `goes back to the last playable track of the order when nothing before the ended one plays`() {
            // Arrange
            val losses = listOf(setOf(4), setOf(4, 2))

            // Act
            val resolutions = losses.map { leave(index = 4, PREVIOUS, ORDER_Y, unplayable = it) }

            // Assert
            assertThat(resolutions).containsExactly(restarted(2), restarted(0)).inOrder()
        }

        @Test
        fun `goes back to the closest playable track when the ended one is lost`() {
            // Arrange
            val order = QueueOrder.sequential(QUEUE_SIZE)

            // Act
            val resolution = leave(index = 1, PREVIOUS, order, unplayable = setOf(1))

            // Assert
            assertThat(resolution).isEqualTo(restarted(0))
        }

        @Test
        fun `plays the first track of the order when next is requested and the whole queue repeats`() {
            // Arrange
            val mode = RepeatMode.ALL

            // Act
            val resolutions =
                listOf(
                    leave(index = 4, NEXT, ORDER_Y, mode),
                    leave(index = 1, NEXT, QueueOrder.sequential(QUEUE_SIZE), mode),
                )

            // Assert
            assertThat(resolutions).containsExactly(restarted(4), moved(0)).inOrder()
        }
    }

    @Test
    fun `enters the following track of the random order when the stopped one is lost`() {
        // Arrange
        val playability = playable(except = setOf(2))

        // Act
        val resolution = resolveResume(index = 2, isAtEnd = false, playability, RepeatMode.OFF, ORDER_X)

        // Assert
        assertThat(resolution).isEqualTo(SkipResolution.EnterTrack(4))
    }

    private companion object {
        const val QUEUE_SIZE = 5

        /** P3, P5, P1, P4, P2. */
        val ORDER_X = QueueOrder(listOf(2, 4, 0, 3, 1))

        /** P5, P2, P4, P1, P3. */
        val ORDER_Y = QueueOrder(listOf(4, 1, 3, 0, 2))
    }
}
