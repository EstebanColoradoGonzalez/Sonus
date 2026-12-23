package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SkipToPreviousUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = SkipToPreviousUseCase(playbackController)

    @Test
    fun `relays one skip to the playback controller when invoked`() =
        runTest {
            // Act
            useCase()

            // Assert
            assertThat(playbackController.skipToPreviousCallCount).isEqualTo(1)
        }
}
