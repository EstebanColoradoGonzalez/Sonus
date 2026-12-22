package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class StopPlaybackUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = StopPlaybackUseCase(playbackController)

    @Test
    fun `relays one stop to the playback controller when invoked`() =
        runTest {
            // Act
            useCase()

            // Assert
            assertThat(playbackController.stopCallCount).isEqualTo(1)
        }
}
