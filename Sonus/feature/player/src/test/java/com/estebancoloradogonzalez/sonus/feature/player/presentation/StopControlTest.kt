package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class StopControlTest {
    @Test
    fun `can only stop when a session is in progress`() {
        // Act
        val stoppable = PlaybackStatus.entries.filter { it.canStop() }

        // Assert
        assertThat(stoppable).containsExactly(
            PlaybackStatus.PREPARING,
            PlaybackStatus.PLAYING,
            PlaybackStatus.INTERRUPTED,
            PlaybackStatus.PAUSED,
            PlaybackStatus.ERROR,
        )
    }
}
