package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class TogglePlayPauseUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = TogglePlayPauseUseCase(playbackController)

    @Test
    fun `delegates the toggle to the playback controller`() =
        runTest {
            // Act
            useCase()

            // Assert
            assertThat(playbackController.togglePlayPauseCallCount).isEqualTo(1)
        }

    @Test
    fun `each invocation relays one toggle intention`() =
        runTest {
            // Act
            useCase()
            useCase()

            // Assert
            assertThat(playbackController.togglePlayPauseCallCount).isEqualTo(2)
        }
}
