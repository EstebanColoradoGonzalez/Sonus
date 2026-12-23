package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ToggleShuffleUseCaseTest {
    @Test
    fun `relays one shuffle change to the playback controller when invoked`() =
        runTest {
            // Arrange
            val playbackController = FakePlaybackController()
            val useCase = ToggleShuffleUseCase(playbackController)

            // Act
            useCase()

            // Assert
            assertThat(playbackController.toggleShuffleCallCount).isEqualTo(1)
        }
}
