package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.DeleteFileBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeFileSystemGateway
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DeleteFileUseCaseTest {
    @Test
    fun `deletes the file of that track when it is confirmed`() =
        runTest {
            // Arrange (QA-01)
            val gateway = FakeFileSystemGateway()
            val deleteFile = DeleteFileUseCase(gateway)

            // Act
            val result = deleteFile(DeleteFileBuilder().withTrackId(7).build())

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(gateway.deleted).containsExactly(7L)
        }

    @Test
    fun `returns ConfirmationRequired and deletes nothing when it is not confirmed`() =
        runTest {
            // Arrange (QA-15)
            val gateway = FakeFileSystemGateway()
            val deleteFile = DeleteFileUseCase(gateway)

            // Act
            val result = deleteFile(DeleteFileBuilder().withConfirmed(false).build())

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.ConfirmationRequired))
            assertThat(gateway.deleted).isEmpty()
        }

    @Test
    fun `tries only once when the file cannot be deleted`() =
        runTest {
            // Arrange (QA-11)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val gateway = FakeFileSystemGateway(failure)
            val deleteFile = DeleteFileUseCase(gateway)

            // Act
            val result = deleteFile(DeleteFileBuilder().withTrackId(7).build())

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(gateway.deleted).containsExactly(7L)
        }
}
