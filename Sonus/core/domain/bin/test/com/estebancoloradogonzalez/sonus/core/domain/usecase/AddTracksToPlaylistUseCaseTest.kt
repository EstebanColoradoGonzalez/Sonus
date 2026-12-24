package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.AddTracksBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FixedTimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class AddTracksToPlaylistUseCaseTest {
    @Test
    fun `adds the track to that playlist when it is asked for`() =
        runTest {
            // Arrange (QA-01)
            val repository = FakePlaylistRepository()
            val addTracks = AddTracksToPlaylistUseCase(repository, FixedTimeProvider(5_000))
            val command = AddTracksBuilder().withPlaylistId(7).withTrackIds(40).build()

            // Act
            val result = addTracks(command)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(1))
            assertThat(repository.added).containsExactly(command to 5_000L)
        }

    @Test
    fun `tries only once when the storage fails`() =
        runTest {
            // Arrange (QA-06)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakePlaylistRepository(addResult = failure)
            val addTracks = AddTracksToPlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val result = addTracks(AddTracksBuilder().build())

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(repository.added).hasSize(1)
        }
}
