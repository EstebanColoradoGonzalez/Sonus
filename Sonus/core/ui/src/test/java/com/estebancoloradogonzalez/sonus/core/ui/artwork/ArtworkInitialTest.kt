package com.estebancoloradogonzalez.sonus.core.ui.artwork

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ArtworkInitialTest {
    @Test
    fun `is the first character in upper case when there is a name`() {
        // Arrange
        val names = listOf("mi Primer Día Sin Ti", "élite", " Norte", "🎵 Suelta", "7 vidas")

        // Act
        val initials = names.map { it.toArtworkInitial() }

        // Assert
        assertThat(initials).containsExactly("M", "É", "N", "🎵", "7").inOrder()
    }

    @Test
    fun `is a note when there is no name`() {
        // Arrange
        val names = listOf(null, "", "  ")

        // Act
        val initials = names.map { it.toArtworkInitial() }

        // Assert
        assertThat(initials.distinct()).containsExactly("♪")
    }
}
