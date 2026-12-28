package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** The first visible row stays when the library changes (US-044 Scenario 4). */
class AnchoredIndexTest {
    @Test
    fun `follows the first row when many come in before it`() {
        // Arrange
        val before = (1_000L..1_100L).toList()
        val after = (1L..500L) + before

        // Act
        val index = anchoredIndex(before, after, first = 20)

        // Assert
        assertThat(index).isEqualTo(520)
    }

    @Test
    fun `takes the next one that is left when the first row is gone`() {
        // Arrange
        val before = listOf(1L, 2L, 3L, 4L)
        val after = listOf(1L, 4L)

        // Act
        val index = anchoredIndex(before, after, first = 1)

        // Assert
        assertThat(index).isEqualTo(1)
    }

    @Test
    fun `gives nothing when no row is left after it`() {
        // Arrange
        val before = listOf(1L, 2L)

        // Act
        val index = anchoredIndex(before, after = listOf(1L), first = 1)

        // Assert
        assertThat(index).isNull()
    }
}
