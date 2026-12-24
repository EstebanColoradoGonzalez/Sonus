package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.RemoveTrackBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FixedTimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class RemoveTrackFromPlaylistUseCaseTest {
    @Test
    fun `removes the track from that playlist when it is asked for`() =
        runTest {
            // Arrange (QA-01)
            val repository = FakePlaylistRepository()
            val removeTrack = RemoveTrackFromPlaylistUseCase(repository, FixedTimeProvider(5_000))
            val command = RemoveTrackBuilder().withPlaylistId(7).withTrackId(41).build()

            // Act
            val result = removeTrack(command)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(true))
            assertThat(repository.removed).containsExactly(command to 5_000L)
        }

    @Test
    fun `tries only once when the storage fails`() =
        runTest {
            // Arrange (QA-08)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakePlaylistRepository(removeResult = failure)
            val removeTrack = RemoveTrackFromPlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val result = removeTrack(RemoveTrackBuilder().build())

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(repository.removed).hasSize(1)
        }
}
