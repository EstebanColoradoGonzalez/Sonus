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
    fun `paused toggles to play`() {
        assertThat(PlaybackStatus.PAUSED.toToggleAction()).isEqualTo(ToggleAction.PLAY)
    }

    @Test
    fun `idle is a no-op`() {
        assertThat(PlaybackStatus.IDLE.toToggleAction()).isEqualTo(ToggleAction.NONE)
    }

    @Test
    fun `stopped is a no-op`() {
        assertThat(PlaybackStatus.STOPPED.toToggleAction()).isEqualTo(ToggleAction.NONE)
    }

    @Test
    fun `error is a no-op`() {
        assertThat(PlaybackStatus.ERROR.toToggleAction()).isEqualTo(ToggleAction.NONE)
    }
}
