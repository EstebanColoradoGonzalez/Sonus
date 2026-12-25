package com.estebancoloradogonzalez.sonus.core.ui.artwork

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ArtworkScaleTest {
    private fun request(
        targetPx: Int,
        isWhole: Boolean,
    ) = ArtworkRequest(ArtworkKey("content://track/1", version = 1), targetPx, isWhole)

    @Test
    fun `leaves the image as it is when it is not larger than needed`() {
        // Arrange
        val request = request(targetPx = 1_000, isWhole = true)

        // Act
        val scale = request.scaleFor(width = 600, height = 600)

        // Assert
        assertThat(scale).isEqualTo(ArtworkScale(sampleSize = 1, sampledSide = 600, targetSide = 600))
    }

    @Test
    fun `reads few pixels when the image is huge`() {
        // Arrange
        val request = request(targetPx = 100, isWhole = false)

        // Act
        val scale = request.scaleFor(width = 6_000, height = 6_000)

        // Assert
        assertThat(scale).isEqualTo(ArtworkScale(sampleSize = 32, sampledSide = 187, targetSide = 100))
    }

    @Test
    fun `measures the shortest side when the image is cropped, and the longest one when it is whole`() {
        // Arrange
        val requests = listOf(false, true).map { request(targetPx = 100, isWhole = it) }

        // Act
        val (cropped, whole) = requests.map { it.scaleFor(width = 1_200, height = 600) }

        // Assert
        assertThat(cropped.targetSide).isEqualTo(200)
        assertThat(whole.targetSide).isEqualTo(100)
    }

    @Test
    fun `limits the longest side when the image is very narrow`() {
        // Arrange
        val request = request(targetPx = 100, isWhole = false)

        // Act
        val scale = request.scaleFor(width = 100, height = 50_000)

        // Assert
        assertThat(scale.targetSide).isEqualTo(400)
    }
}
