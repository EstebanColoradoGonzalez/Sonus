package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Queue positions are zero-based: P1 is 0 and P5 is 4. */
class QueueAdvanceTest {
    @Nested
    inner class AfterEnd {
        private fun nextAfter(
            index: Int,
            mode: RepeatMode,
        ) = nextIndexAfterEnd(index, QUEUE_SIZE, mode)

        @Test
        fun `follows the queue when there is a track after and one track does not repeat`() {
            // Arrange
            val cases = listOf(RepeatMode.OFF, RepeatMode.ALL)

            // Act
            val next = cases.map { nextAfter(index = 2, it) }

            // Assert
            assertThat(next).containsExactly(3, 3)
        }

        @Test
        fun `ends the queue when the last track ends without repetition`() {
            // Arrange
            val mode = RepeatMode.OFF

            // Act
            val next = nextAfter(index = 4, mode)

            // Assert
            assertThat(next).isNull()
        }

        @Test
        fun `goes back to the first track when the last one ends and the whole queue repeats`() {
            // Arrange
            val mode = RepeatMode.ALL

            // Act
            val next = nextAfter(index = 4, mode)

            // Assert
            assertThat(next).isEqualTo(0)
        }

        @Test
        fun `stays on the track when one track repeats`() {
            // Arrange
            val cases = listOf(2, 4)

            // Act
            val next = cases.map { nextAfter(it, RepeatMode.ONE) }

            // Assert
            assertThat(next).containsExactly(2, 4).inOrder()
        }
    }

    @Nested
    inner class AfterFailure {
        private fun nextAfter(
            index: Int,
            mode: RepeatMode,
            failed: Set<Int> = setOf(index),
        ) = nextIndexAfterFailure(index, QUEUE_SIZE, mode, failed)

        @Test
        fun `tries the following track when one track repeats`() {
            // Arrange
            val mode = RepeatMode.ONE

            // Act
            val next = nextAfter(index = 2, mode)

            // Assert
            assertThat(next).isEqualTo(3)
        }

        @Test
        fun `ends the queue when the last track fails and the whole queue does not repeat`() {
            // Arrange
            val cases = listOf(RepeatMode.OFF, RepeatMode.ONE)

            // Act
            val next = cases.map { nextAfter(index = 4, it) }

            // Assert
            assertThat(next).containsExactly(null, null)
        }

        @Test
        fun `goes on through the other end when the whole queue repeats`() {
            // Arrange
            val mode = RepeatMode.ALL

            // Act
            val next = nextAfter(index = 4, mode)

            // Assert
            assertThat(next).isEqualTo(0)
        }

        @Test
        fun `ends the queue when every track failed and the whole queue repeats`() {
            // Arrange
            val failed = setOf(2, 3, 4, 0, 1)

            // Act
            val next = nextAfter(index = 1, RepeatMode.ALL, failed)

            // Assert
            assertThat(next).isNull()
        }
    }

    private companion object {
        const val QUEUE_SIZE = 5
    }
}
