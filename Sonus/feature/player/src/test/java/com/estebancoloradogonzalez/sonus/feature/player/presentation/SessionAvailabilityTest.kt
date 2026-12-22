package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class SessionAvailabilityTest {
    @Test
    fun `offers the repeat control in every status when there is a session`() {
        // Arrange
        val statuses = PlaybackStatus.entries

        // Act
        val withoutSession = statuses.filterNot { it.hasSession() }

        // Assert
        assertThat(withoutSession).containsExactly(PlaybackStatus.IDLE)
    }
}
