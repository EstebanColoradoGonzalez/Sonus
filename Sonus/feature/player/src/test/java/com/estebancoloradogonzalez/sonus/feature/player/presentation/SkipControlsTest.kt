package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class SkipControlsTest {
    @Test
    fun `enables both controls when there is a session in progress or stopped`() {
        // Arrange
        val inProgress =
            listOf(
                PlaybackStatus.PLAYING,
                PlaybackStatus.PAUSED,
                PlaybackStatus.PREPARING,
                PlaybackStatus.ERROR,
                PlaybackStatus.STOPPED,
            )

        // Act
        val controls =
            RepeatMode.entries.flatMap { mode -> inProgress.map { it.toSkipControls(mode) } }.distinct()

        // Assert
        assertThat(controls).containsExactly(SkipControls(isPreviousEnabled = true, isNextEnabled = true))
    }

    @Test
    fun `disables next when the queue has ended and does not repeat as a whole`() {
        // Arrange
        val modes = listOf(RepeatMode.OFF, RepeatMode.ONE)

        // Act
        val controls = modes.map { PlaybackStatus.QUEUE_ENDED.toSkipControls(it) }

        // Assert
        assertThat(controls.distinct())
            .containsExactly(SkipControls(isPreviousEnabled = true, isNextEnabled = false))
    }

    @Test
    fun `enables next when the queue has ended and the whole queue repeats`() {
        // Arrange
        val status = PlaybackStatus.QUEUE_ENDED

        // Act
        val controls = status.toSkipControls(RepeatMode.ALL)

        // Assert
        assertThat(controls).isEqualTo(SkipControls(isPreviousEnabled = true, isNextEnabled = true))
    }

    @Test
    fun `hides the controls when there is no session`() {
        // Act
        val controls = PlaybackStatus.IDLE.toSkipControls(RepeatMode.ALL)

        // Assert
        assertThat(controls).isNull()
    }
}
