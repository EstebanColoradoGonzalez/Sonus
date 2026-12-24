package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.PlaylistViewBuilder
import com.estebancoloradogonzalez.sonus.core.domain.builder.RenamePlaylistBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FixedTimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class RenamePlaylistUseCaseTest {
    private val running = PlaylistViewBuilder().withId(1).withName("Para correr").build()
    private val trips = PlaylistViewBuilder().withId(2).withName("Viajes").build()
    private val mood = PlaylistViewBuilder().withId(3).withName("Ánimo").build()

    private fun renaming(
        playlistId: Long,
        newName: String,
    ) = RenamePlaylistBuilder().withPlaylistId(playlistId).withNewName(newName).build()

    @Test
    fun `saves the name as it is written when it is valid`() =
        runTest {
            // Arrange (QA-01, QA-11)
            val repository = FakePlaylistRepository(listOf(running, trips))
            val renamePlaylist = RenamePlaylistUseCase(repository, FixedTimeProvider(5_000))
            val names = listOf("Gimnasio", "  Para  andar  ", "Rock\nPop")

            // Act
            val results = names.map { renamePlaylist(renaming(trips.id, it)) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(Unit))
            assertThat(repository.renamed)
                .containsExactly(
                    trips.copy(name = "Gimnasio") to 5_000L,
                    trips.copy(name = "Para  andar") to 5_000L,
                    trips.copy(name = "Rock Pop") to 5_000L,
                ).inOrder()
        }

    @Test
    fun `returns ValidationBlankName and changes nothing when the name is blank`() =
        runTest {
            // Arrange (QA-04)
            val repository = FakePlaylistRepository(listOf(running))
            val renamePlaylist = RenamePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val results = listOf("", "   ", "\n").map { renamePlaylist(renaming(running.id, it)) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Failure(DomainError.ValidationBlankName))
            assertThat(repository.renamed).isEmpty()
        }

    @Test
    fun `keeps the first 100 characters when the name is longer`() =
        runTest {
            // Arrange (QA-07)
            val repository = FakePlaylistRepository(listOf(running))
            val renamePlaylist = RenamePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            renamePlaylist(renaming(running.id, "b".repeat(101)))

            // Assert
            assertThat(repository.renamed.single().first.name).isEqualTo("b".repeat(100))
        }

    @Test
    fun `keeps the one created before first when both have the same name`() =
        runTest {
            // Arrange (QA-06)
            val repository = FakePlaylistRepository(listOf(running, trips, mood))
            val renamePlaylist = RenamePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            renamePlaylist(renaming(trips.id, "Para correr"))
            renamePlaylist(renaming(running.id, "para correr"))
            val playlists = ListPlaylistsUseCase(repository)().first()

            // Assert
            assertThat(playlists)
                .containsExactly(mood, running.copy(name = "para correr"), trips.copy(name = "Para correr"))
                .inOrder()
        }

    @Test
    fun `moves the playlist to its new place when its name goes elsewhere in the order`() =
        runTest {
            // Arrange (QA-03)
            val repository = FakePlaylistRepository(listOf(running, trips, mood))
            val renamePlaylist = RenamePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            renamePlaylist(renaming(mood.id, "Zamba"))
            val playlists = ListPlaylistsUseCase(repository)().first()

            // Assert
            assertThat(playlists).containsExactly(running, trips, mood.copy(name = "Zamba")).inOrder()
        }

    @Test
    fun `tries only once when the storage fails`() =
        runTest {
            // Arrange (QA-09)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakePlaylistRepository(listOf(running), renameResult = failure)
            val renamePlaylist = RenamePlaylistUseCase(repository, FixedTimeProvider())

            // Act
            val result = renamePlaylist(renaming(running.id, "Gimnasio"))

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(repository.renamed).hasSize(1)
        }
}
