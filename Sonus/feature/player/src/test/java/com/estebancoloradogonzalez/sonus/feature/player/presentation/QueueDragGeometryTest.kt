package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class QueueDragGeometryTest {
    /** Five rows of 100 pixels, except the third one, of 200. */
    private val rows =
        listOf(
            RowBounds(index = 0, top = 0f, size = 100f),
            RowBounds(index = 1, top = 100f, size = 100f),
            RowBounds(index = 2, top = 200f, size = 200f),
            RowBounds(index = 3, top = 400f, size = 100f),
            RowBounds(index = 4, top = 500f, size = 100f),
        )

    private fun placeAt(
        index: Int,
        top: Float,
    ) = placeOf(rows[index].copy(top = top), rows)

    @Test
    fun `keeps its place when no center has been passed`() {
        // Arrange
        val tops = listOf(51f, 100f, 199f)

        // Act
        val places = tops.map { placeAt(index = 1, top = it) }

        // Assert
        assertThat(places.distinct()).containsExactly(1)
    }

    @Test
    fun `takes the place of the furthest row when its center has been passed`() {
        // Arrange
        val tops = listOf(49f, 201f, 351f, 451f)

        // Act
        val places = tops.map { placeAt(index = 1, top = it) }

        // Assert
        assertThat(places).containsExactly(0, 2, 3, 4).inOrder()
    }

    @Test
    fun `stays at the end of the list when it is held beyond it`() {
        // Arrange
        val tops = listOf(-5_000f, 5_000f)

        // Act
        val places = tops.map { placeAt(index = 1, top = it) }

        // Assert
        assertThat(places).containsExactly(0, 4).inOrder()
    }

    @Test
    fun `scrolls faster towards the edge when more of the row is out`() {
        // Arrange
        val tops = listOf(-500f, -50f, -25f, 0f, 500f, 525f, 900f)

        // Act
        val speeds = tops.map { scrollSpeedOf(RowBounds(index = 0, top = it, size = 100f), viewportSize = 600f) }

        // Assert
        assertThat(speeds).containsExactly(-1f, -1f, -0.5f, 0f, 0f, 0.5f, 1f).inOrder()
    }
}
