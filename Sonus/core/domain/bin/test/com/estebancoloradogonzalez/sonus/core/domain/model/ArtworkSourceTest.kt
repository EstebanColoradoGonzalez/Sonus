package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ArtworkSourceTest {
    @Test
    fun `is the file of the track and its version when it carries artwork`() {
        // Arrange
        val track = TrackViewBuilder().withEmbeddedArtwork(true).build()
        val place = QueueTrackViewBuilder().withEmbeddedArtwork(true).build()
        val album = AlbumViewBuilder().withArtworkUri("content://track/1").build()

        // Act
        val artworks = listOf(track.artwork, place.artwork, album.artwork)

        // Assert
        assertThat(artworks.distinct()).containsExactly(ArtworkSource("content://track/1", 7))
    }

    @Test
    fun `is null when there is no artwork`() {
        // Arrange
        val track = TrackViewBuilder().withEmbeddedArtwork(false).build()
        val place = QueueTrackViewBuilder().withEmbeddedArtwork(false).build()
        val album = AlbumViewBuilder().withArtworkUri(null).build()

        // Act
        val artworks = listOf(track.artwork, place.artwork, album.artwork)

        // Assert
        assertThat(artworks.distinct()).containsExactly(null)
    }
}
