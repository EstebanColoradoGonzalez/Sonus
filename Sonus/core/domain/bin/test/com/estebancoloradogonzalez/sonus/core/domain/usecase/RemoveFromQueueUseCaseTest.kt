package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.RemoveFromQueueBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class RemoveFromQueueUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = RemoveFromQueueUseCase(playbackController)

    @Test
    fun `relays the place when invoked`() =
        runTest {
            // Arrange
            val command = RemoveFromQueueBuilder().withQueueItemId(7).build()

            // Act
            val result = useCase(command)

            // Assert
            assertThat(playbackController.removed).containsExactly(7L)
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `returns the failure when the place already left the queue`() =
        runTest {
            // Arrange
            val failure = OperationResult.Failure(DomainError.EntityNotFound("queue_item", 100))
            playbackController.removeResult = failure

            // Act
            val result = useCase(RemoveFromQueueBuilder().build())

            // Assert
            assertThat(result).isEqualTo(failure)
        }
}
