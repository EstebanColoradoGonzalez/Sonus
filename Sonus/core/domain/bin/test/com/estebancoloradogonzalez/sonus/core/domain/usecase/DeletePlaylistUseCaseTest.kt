package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.DeletePlaylistBuilder
import com.estebancoloradogonzalez.sonus.core.domain.builder.PlaylistViewBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DeletePlaylistUseCaseTest {
    private val short = PlaylistViewBuilder().withId(1).withName("Viajes").build()
    private val long = PlaylistViewBuilder().withId(2).withName("Viajes").build()

    @Test
    fun `deletes only that playlist when another has the same name`() =
        runTest {
            // Arrange (QA-01, QA-07)
            val repository = FakePlaylistRepository(playlists = listOf(short, long))
            val deletePlaylist = DeletePlaylistUseCase(repository)

            // Act
            val result = deletePlaylist(DeletePlaylistBuilder().withPlaylistId(short.id).build())
            val left = repository.observeAll().first()

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(left).containsExactly(long)
        }

    @Test
    fun `tries only once when the storage fails`() =
        runTest {
            // Arrange (QA-08)
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakePlaylistRepository(deleteResult = failure)
            val deletePlaylist = DeletePlaylistUseCase(repository)

            // Act
            val result = deletePlaylist(DeletePlaylistBuilder().withPlaylistId(7).build())

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(repository.deleted).containsExactly(7L)
        }
}
