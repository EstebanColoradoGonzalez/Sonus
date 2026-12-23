package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode.ALL
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode.OFF
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode.ONE
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** What follows the current track when it is removed (US-021). Queue positions are zero-based: P1 is 0 and P5 is 4. */
class SkipResolutionRemovalTest {
    private val original = QueueOrder.sequential(5)
    private val unknown = List<Boolean?>(5) { null }

    private fun unplayable(vararg indexes: Int): List<Boolean?> = List(5) { if (it in indexes) false else null }

    private fun entering(index: Int) = SkipResolution.PlayTrack(index, fromStart = false)

    @Nested
    inner class Successor {
        @Test
        fun `goes to the track that follows when there is one`() {
            // Arrange
            val modes = RepeatMode.entries

            // Act
            val successors = modes.map { resolveSuccessor(1, unknown, it, original) }

            // Assert
            assertThat(successors.distinct()).containsExactly(entering(2))
        }

        @Test
        fun `follows the random order when shuffle is on`() {
            // Arrange
            val shuffled = QueueOrder(listOf(2, 4, 0, 3, 1))

            // Act
            val successor = resolveSuccessor(4, unknown, OFF, shuffled)

            // Assert
            assertThat(successor).isEqualTo(entering(0))
        }

        @Test
        fun `goes round or ends before it when the last track is removed`() {
            // Arrange
            val modes = listOf(ALL, OFF, ONE)

            // Act
            val successors = modes.map { resolveSuccessor(4, unknown, it, original) }

            // Assert
            assertThat(successors)
                .containsExactly(entering(0), SkipResolution.EndQueue(3), SkipResolution.EndQueue(3))
                .inOrder()
        }

        @Test
        fun `passes over the closest tracks when they are known to be unplayable`() {
            // Arrange
            val cases =
                listOf(Triple(1, OFF, unplayable(2)), Triple(4, ALL, unplayable(0)), Triple(4, OFF, unplayable(3)))

            // Act
            val successors = cases.map { (index, mode, known) -> resolveSuccessor(index, known, mode, original) }

            // Assert
            assertThat(successors)
                .containsExactly(entering(3), entering(1), SkipResolution.EndQueue(2))
                .inOrder()
        }

        @Test
        fun `ends at the closest track that remains when none can be played`() {
            // Arrange
            val known = unplayable(0, 2, 3, 4)
            val indexes = listOf(1, 0)

            // Act
            val successors = indexes.map { resolveSuccessor(it, unplayable(0, 1, 2, 3, 4), OFF, original) }
            val repeating = resolveSuccessor(1, known, ALL, original)

            // Assert
            assertThat(successors)
                .containsExactly(SkipResolution.EndQueue(0), SkipResolution.EndQueue(1))
                .inOrder()
            assertThat(repeating).isEqualTo(SkipResolution.EndQueue(0))
        }
    }

    @Nested
    inner class Entry {
        private fun enter(
            playability: List<Boolean?>,
            mode: RepeatMode = OFF,
        ) = resolveEntry(index = 2, fallback = 1, playability, mode, original)

        @Test
        fun `asks to check the track when it is unknown whether it plays`() {
            // Arrange
            val playability = unknown

            // Act
            val resolution = enter(playability)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.NeedsCheck(2))
        }

        @Test
        fun `plays the first track that can be played when some cannot`() {
            // Arrange
            val cases =
                listOf(
                    listOf(true, true, true, true, true) to OFF,
                    listOf(true, true, false, true, true) to OFF,
                    listOf(true, true, false, false, false) to ALL,
                )

            // Act
            val resolutions = cases.map { (playability, mode) -> enter(playability, mode) }

            // Assert
            assertThat(resolutions).containsExactly(entering(2), entering(3), entering(0)).inOrder()
        }

        @Test
        fun `ends the queue before it, or at the fallback, when nothing follows`() {
            // Arrange
            val cases = listOf(listOf(true, false, false, false, false), List(5) { false })

            // Act
            val resolutions = cases.map { enter(it) }

            // Assert
            assertThat(resolutions)
                .containsExactly(SkipResolution.EndQueue(0), SkipResolution.EndQueue(1))
                .inOrder()
        }
    }
}
