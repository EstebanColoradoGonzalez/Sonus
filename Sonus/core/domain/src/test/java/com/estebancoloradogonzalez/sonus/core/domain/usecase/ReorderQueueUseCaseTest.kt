package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.ReorderQueueBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ReorderQueueUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = ReorderQueueUseCase(playbackController)

    @Test
    fun `relays the order and the moved place when invoked`() =
        runTest {
            // Arrange
            val command = ReorderQueueBuilder().withOrder(3, 1, 2).withMoved(3).build()

            // Act
            val result = useCase(command)

            // Assert
            assertThat(playbackController.reordered).containsExactly(command)
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `returns the failure when the queue had changed`() =
        runTest {
            // Arrange
            val failure = OperationResult.Failure(DomainError.ReorderMismatch)
            playbackController.reorderResult = failure

            // Act
            val result = useCase(ReorderQueueBuilder().build())

            // Assert
            assertThat(result).isEqualTo(failure)
        }
}
