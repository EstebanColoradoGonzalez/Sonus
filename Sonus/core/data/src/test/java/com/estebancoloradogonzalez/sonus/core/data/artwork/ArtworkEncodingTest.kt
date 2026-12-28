package com.estebancoloradogonzalez.sonus.core.data.artwork

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** An "image" is only the length of its longest side, and [encode] says how much it weighs at each quality. */
class ArtworkEncodingTest {
    private fun encode(
        side: Int,
        weigh: (side: Int, quality: Int) -> Int,
    ): Pair<Int, Int> {
        var usedQuality = 0
        val (saved, _) =
            encodeWithinLimits(side, resize = { it }) { image, quality ->
                usedQuality = quality
                ByteArray(weigh(image, quality))
            }
        return saved to usedQuality
    }

    @Test
    fun `keeps the size of the image when it is small and light`() {
        // Arrange
        val side = 800

        // Act
        val saved = encode(side) { _, _ -> 1_000 }

        // Assert
        assertThat(saved).isEqualTo(800 to 90)
    }

    @Test
    fun `reduces the image to the largest size allowed when it is larger`() {
        // Arrange
        val side = 4_000

        // Act
        val saved = encode(side) { _, _ -> 1_000 }

        // Assert
        assertThat(saved).isEqualTo(1_500 to 90)
    }

    @Test
    fun `lowers the quality before the size when the image is too heavy`() {
        // Arrange
        val weigh = { _: Int, quality: Int -> if (quality > 70) 1_000_001 else 1_000_000 }

        // Act
        val saved = encode(1_500, weigh)

        // Assert
        assertThat(saved).isEqualTo(1_500 to 70)
    }

    @Test
    fun `makes the image smaller when the lowest quality is not enough`() {
        // Arrange
        val weigh = { side: Int, _: Int -> if (side > 1_000) 2_000_000 else 900_000 }

        // Act
        val saved = encode(1_500, weigh)

        // Assert
        assertThat(saved).isEqualTo(960 to 90)
    }

    @Test
    fun `never reads fewer pixels than are kept when the image is large`() {
        // Arrange
        val sides = listOf(1, 1_500, 2_999, 3_000, 4_000, 6_000, 12_000)

        // Act
        val samples = sides.map(::sampleSizeFor)

        // Assert
        assertThat(samples).containsExactly(1, 1, 1, 2, 2, 4, 8).inOrder()
    }
}
