package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class RestoreSessionUseCaseTest {
    private val controller = FakePlaybackController()
    private val useCase = RestoreSessionUseCase(controller)

    @Test
    fun `returns Success when there is a session`() =
        runTest {
            // Arrange
            controller.restoreResult = OperationResult.Success(Unit)

            // Act
            val result = useCase()

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `returns NoActiveSession when nothing can be restored`() =
        runTest {
            // Arrange
            val failure = OperationResult.Failure(DomainError.NoActiveSession)
            controller.restoreResult = failure

            // Act
            val result = useCase()

            // Assert
            assertThat(result).isEqualTo(failure)
        }
}
