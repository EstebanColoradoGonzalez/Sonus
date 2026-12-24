package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FixedTimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class CreatePlaylistUseCaseTest {
    @Test
    fun `creates the playlist with the normalized name when it is valid`() =
        runTest {
            // Arrange
            val repository = FakePlaylistRepository(result = OperationResult.Success(7))
            val createPlaylist = CreatePlaylistUseCase(repository, FixedTimeProvider(5_000))

            // Act
            val result = createPlaylist(PlaylistCommand.Create("  Para correr "))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(7L))
            assertThat(repository.created).containsExactly("Para correr" to 5_000L)
        }

    @Test
    fun `returns ValidationBlankName and creates nothing when the name is blank`() =
        runTest {
            // Arrange (QA-04)
            val repository = FakePlaylistRepository()
            val createPlaylist = CreatePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val results = listOf("", "   ", "\n").map { createPlaylist(PlaylistCommand.Create(it)) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Failure(DomainError.ValidationBlankName))
            assertThat(repository.created).isEmpty()
        }

    @Test
    fun `creates another playlist when the name is repeated`() =
        runTest {
            // Arrange (QA-05)
            val repository = FakePlaylistRepository()
            val createPlaylist = CreatePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            repeat(2) { createPlaylist(PlaylistCommand.Create("Para correr")) }

            // Assert
            assertThat(repository.created.map { it.first }).containsExactly("Para correr", "Para correr")
        }

    @Test
    fun `tries only once when the storage fails`() =
        runTest {
            // Arrange (QA-09)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakePlaylistRepository(result = failure)
            val createPlaylist = CreatePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val result = createPlaylist(PlaylistCommand.Create("Para correr"))

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(repository.created).hasSize(1)
        }

    @Test
    fun `creates the playlist with its first track when there is one`() =
        runTest {
            // Arrange (US-034 QA-03)
            val repository = FakePlaylistRepository()
            val createPlaylist = CreatePlaylistUseCase(repository, FixedTimeProvider(5_000))

            // Act
            createPlaylist(PlaylistCommand.Create("  Viajes  ", firstTrackId = 40))

            // Assert
            assertThat(repository.created).containsExactly("Viajes" to 5_000L)
            assertThat(repository.firstTracks).containsExactly(40L)
        }
}
