package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.AlbumTrackNumberBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeCatalogBrowseRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumNumbering
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObserveAlbumNumberingUseCaseTest {
    private val album = AlbumKey(name = "The Wall", artistName = "Pink Floyd")

    @Test
    fun `leaves out only the edited track when another has the same title`() =
        runTest {
            // Arrange
            val edited = AlbumTrackNumberBuilder().withTrackId(5).build()
            val other = AlbumTrackNumberBuilder().withTrackId(6).build()
            val repository = FakeCatalogBrowseRepository(albumNumbers = OperationResult.Success(listOf(edited, other)))

            // Act
            val result = ObserveAlbumNumberingUseCase(repository)(5, album).first()

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(AlbumNumbering(album, listOf(other))))
            assertThat(repository.receivedAlbumKey).isEqualTo(album)
        }

    @Test
    fun `returns the failure when the library cannot be read`() =
        runTest {
            // Arrange
            val failure = OperationResult.Failure(DomainError.StorageIo)
            val repository = FakeCatalogBrowseRepository(albumNumbers = failure)

            // Act
            val result = ObserveAlbumNumberingUseCase(repository)(5, album).first()

            // Assert
            assertThat(result).isEqualTo(failure)
        }
}
