package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.ReorderPlaylistBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FixedTimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ReorderPlaylistUseCaseTest {
    @Test
    fun `moves the track within that playlist when it is asked for`() =
        runTest {
            // Arrange (QA-01)
            val repository = FakePlaylistRepository()
            val reorderPlaylist = ReorderPlaylistUseCase(repository, FixedTimeProvider(5_000))
            val command = ReorderPlaylistBuilder().withPlaylistId(7).withMove(41, listOf(41, 40)).build()

            // Act
            val result = reorderPlaylist(command)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(repository.reordered).containsExactly(command to 5_000L)
        }

    @Test
    fun `tries only once when the storage fails`() =
        runTest {
            // Arrange (QA-07)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakePlaylistRepository(reorderResult = failure)
            val reorderPlaylist = ReorderPlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val result = reorderPlaylist(ReorderPlaylistBuilder().build())

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(repository.reordered).hasSize(1)
        }
}
