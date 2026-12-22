package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SkipToNextUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = SkipToNextUseCase(playbackController)

    @Test
    fun `relays one skip to the playback controller when invoked`() =
        runTest {
            // Act
            useCase()

            // Assert
            assertThat(playbackController.skipToNextCallCount).isEqualTo(1)
        }
}
