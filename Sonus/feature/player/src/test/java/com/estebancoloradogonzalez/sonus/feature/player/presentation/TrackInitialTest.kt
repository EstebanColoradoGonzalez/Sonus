package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TrackInitialTest {
    @Test
    fun `is a note only when the title is unknown`() {
        // Arrange
        val titles = listOf("mi Primer Día Sin Ti", null)

        // Act
        val initials = titles.map { it.toTrackInitial() }

        // Assert
        assertThat(initials).containsExactly("M", "♪").inOrder()
    }
}
