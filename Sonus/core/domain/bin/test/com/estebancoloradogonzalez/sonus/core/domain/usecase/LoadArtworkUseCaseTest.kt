package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeArtworkRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class LoadArtworkUseCaseTest {
    @Test
    fun `gives the image of the file, or nothing when it carries none`() =
        runTest {
            // Arrange
            val image = byteArrayOf(1, 2, 3)
            val loadArtwork = LoadArtworkUseCase(FakeArtworkRepository(mapOf("content://track/1" to image)))

            // Act
            val images = listOf(loadArtwork("content://track/1"), loadArtwork("content://track/2"))

            // Assert
            assertThat(images).containsExactly(image, null).inOrder()
        }
}
