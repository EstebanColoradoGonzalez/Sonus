package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LibraryNodeTest {
    @Test
    fun `has no artwork to change when its tracks are not of an album`() {
        // Arrange (QA-19)
        val album = LibraryNode.AlbumTracks(albumId = 3, albumName = "The Wall")
        val none = LibraryNode.AlbumTracks(albumId = 1, albumName = "")
        val artist = LibraryNode.ArtistTracks(artistId = 3, artistName = "Pink Floyd")

        // Act
        val ids = listOf(album, none, artist).map { it.artworkAlbumId }

        // Assert
        assertThat(ids).containsExactly(3L, null, null).inOrder()
    }
}
