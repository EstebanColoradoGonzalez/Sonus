package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PlaybackToggleTest {
    @Test
    fun `playing toggles to pause`() {
        assertThat(PlaybackStatus.PLAYING.toToggleAction()).isEqualTo(ToggleAction.PAUSE)
    }

    @Test
    fun `preparing toggles to pause`() {
        assertThat(PlaybackStatus.PREPARING.toToggleAction()).isEqualTo(ToggleAction.PAUSE)
    }

    @Test
    fun `pauses when it waits for another app`() {
        // Act
        val action = PlaybackStatus.INTERRUPTED.toToggleAction()

        // Assert
        assertThat(action).isEqualTo(ToggleAction.PAUSE)
    }

    @Test
    fun `paused toggles to play`() {
        assertThat(PlaybackStatus.PAUSED.toToggleAction()).isEqualTo(ToggleAction.PLAY)
    }

    @Test
    fun `idle is a no-op`() {
        assertThat(PlaybackStatus.IDLE.toToggleAction()).isEqualTo(ToggleAction.NONE)
    }

    @Test
    fun `resumes when the session is stopped`() {
        // Act
        val action = PlaybackStatus.STOPPED.toToggleAction()

        // Assert
        assertThat(action).isEqualTo(ToggleAction.PLAY)
    }

    @Test
    fun `does nothing when the queue has ended`() {
        // Act
        val action = PlaybackStatus.QUEUE_ENDED.toToggleAction()

        // Assert
        assertThat(action).isEqualTo(ToggleAction.NONE)
    }

    @Test
    fun `error is a no-op`() {
        assertThat(PlaybackStatus.ERROR.toToggleAction()).isEqualTo(ToggleAction.NONE)
    }
}
