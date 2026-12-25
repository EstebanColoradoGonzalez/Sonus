package com.estebancoloradogonzalez.sonus.core.ui.artwork

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ArtworkCacheTest {
    /** Room for two images of 10 x 10. */
    private val cache = ArtworkCache(maxBytes = 800)

    private fun request(track: Int) =
        ArtworkRequest(ArtworkKey("content://track/$track", version = 1), targetPx = 10, isWhole = false)

    @Test
    fun `drops the image seen longest ago when there is no room for another`() {
        // Arrange
        cache.put(request(1), FakeImageBitmap(10))
        cache.put(request(2), FakeImageBitmap(10))
        cache.get(request(1))

        // Act
        cache.put(request(3), FakeImageBitmap(10))

        // Assert
        assertThat((1..3).filter { cache.get(request(it)) != null }).containsExactly(1, 3)
    }

    @Test
    fun `counts an image once when it is kept again`() {
        // Arrange
        cache.put(request(1), FakeImageBitmap(10))

        // Act
        repeat(5) { cache.put(request(2), FakeImageBitmap(10)) }

        // Assert
        assertThat((1..2).filter { cache.get(request(it)) != null }).containsExactly(1, 2)
    }

    @Test
    fun `keeps nothing when a single image is over the limit`() {
        // Arrange
        val image = FakeImageBitmap(100)

        // Act
        cache.put(request(1), image)

        // Assert
        assertThat(cache.get(request(1))).isNull()
    }
}
