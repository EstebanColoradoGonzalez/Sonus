package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeCatalogBrowseRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumViewBuilder
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ListAlbumsUseCaseTest {
    @Test
    fun `emits the albums and forwards the content type when they are observed`() =
        runTest {
            // Arrange
            val expected = listOf(AlbumViewBuilder().withArtworkUri("content://track/1").build())
            val repository = FakeCatalogBrowseRepository(albums = expected)
            val useCase = ListAlbumsUseCase(repository)

            // Act
            val result = useCase(ContentType.MUSIC).first()

            // Assert
            assertThat(result).isEqualTo(expected)
            assertThat(repository.receivedAlbumsContentType).isEqualTo(ContentType.MUSIC)
        }
}
