package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ListeningPointTest {
    @Test
    fun `is usable when it is within the file`() {
        // Act
        val isUsable = isUsableStart(positionMs = 2_400_000, durationMs = DURATION_MS, isSeekable = true)

        // Assert
        assertThat(isUsable).isTrue()
    }

    @Test
    fun `is not usable when it is at the end of the file or beyond`() {
        // Act
        val results = listOf(DURATION_MS, 4_200_000L).map { isUsableStart(it, DURATION_MS, isSeekable = true) }

        // Assert
        assertThat(results).containsExactly(false, false)
    }

    @Test
    fun `is only usable at the beginning when the file does not allow seeking`() {
        // Act
        val results = listOf(0L, 60_000L).map { isUsableStart(it, DURATION_MS, isSeekable = false) }

        // Assert
        assertThat(results).containsExactly(true, false).inOrder()
    }

    @Test
    fun `is usable when the duration is unknown`() {
        // Act
        val isUsable = isUsableStart(positionMs = 60_000, durationMs = 0, isSeekable = true)

        // Assert
        assertThat(isUsable).isTrue()
    }

    private companion object {
        const val DURATION_MS = 3_600_000L
    }
}
