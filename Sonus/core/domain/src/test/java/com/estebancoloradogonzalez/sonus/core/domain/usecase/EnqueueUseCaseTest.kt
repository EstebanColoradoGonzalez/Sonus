package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.EnqueueBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class EnqueueUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = EnqueueUseCase(playbackController)

    @Test
    fun `relays the track and its place when invoked`() =
        runTest {
            // Arrange
            val command = EnqueueBuilder().withMode(EnqueueMode.APPEND).build()

            // Act
            val result = useCase(command)

            // Assert
            assertThat(playbackController.enqueued).containsExactly(command)
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `returns NoActiveSession when the engine has no queue`() =
        runTest {
            // Arrange
            val failure = OperationResult.Failure(DomainError.NoActiveSession)
            playbackController.enqueueResult = failure

            // Act
            val result = useCase(EnqueueBuilder().build())

            // Assert
            assertThat(result).isEqualTo(failure)
        }
}
