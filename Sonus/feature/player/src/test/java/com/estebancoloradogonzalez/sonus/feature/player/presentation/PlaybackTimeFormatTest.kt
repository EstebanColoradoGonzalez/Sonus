package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PlaybackTimeFormatTest {
    @Test
    fun `uses minutes and seconds when the track is shorter than an hour`() {
        // Act
        val times = listOf(times(5_000, 222_000), times(600_000, 3_599_000))

        // Assert
        assertThat(times).containsExactly("0:05" to "3:42", "10:00" to "59:59").inOrder()
    }

    @Test
    fun `uses hours in both times when the track lasts an hour or more`() {
        // Act
        val times = listOf(times(5_000, 3_600_000), times(1_990_000, 3_729_000))

        // Assert
        assertThat(times).containsExactly("0:00:05" to "1:00:00", "0:33:10" to "1:02:09").inOrder()
    }

    private fun times(
        positionMs: Long,
        durationMs: Long,
    ): Pair<String, String?> {
        val bar = SeekBarUiState(positionMs, durationMs, isEnabled = true)
        return bar.elapsedTime to bar.totalTime
    }
}
