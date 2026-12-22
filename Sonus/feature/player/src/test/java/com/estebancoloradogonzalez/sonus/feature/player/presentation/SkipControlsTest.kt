package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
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
        val controls = inProgress.map { it.toSkipControls() }.distinct()

        // Assert
        assertThat(controls).containsExactly(SkipControls(isPreviousEnabled = true, isNextEnabled = true))
    }

    @Test
    fun `disables next when the queue has ended`() {
        // Act
        val controls = PlaybackStatus.QUEUE_ENDED.toSkipControls()

        // Assert
        assertThat(controls).isEqualTo(SkipControls(isPreviousEnabled = true, isNextEnabled = false))
    }

    @Test
    fun `hides the controls when there is no session`() {
        // Act
        val controls = PlaybackStatus.IDLE.toSkipControls()

        // Assert
        assertThat(controls).isNull()
    }
}
