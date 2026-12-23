package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LibraryUiStateTest {
    private val album =
        LibraryUiState(
            backStack =
                listOf(LibraryNode.Root(BrowseDimension.ALBUMS), LibraryNode.AlbumTracks(albumId = 30, "Opera")),
            content = LibraryContent.Tracks(emptyList()),
            isLoading = false,
        )

    @Test
    fun `offers to shuffle the album when its tracks are loaded`() {
        // Arrange
        val state = album

        // Act
        val albumId = state.shuffleAlbumId

        // Assert
        assertThat(albumId).isEqualTo(30L)
    }

    @Test
    fun `offers to shuffle the album when the search finds nothing`() {
        // Arrange
        val state = album.copy(textFilter = "zzz")

        // Act
        val albumId = state.shuffleAlbumId

        // Assert
        assertThat(albumId).isEqualTo(30L)
    }

    @Test
    fun `does not offer to shuffle when the tracks are not loaded yet`() {
        // Arrange
        val states = listOf(album.copy(isLoading = true), album.copy(content = LibraryContent.Albums(emptyList())))

        // Act
        val albumIds = states.map { it.shuffleAlbumId }

        // Assert
        assertThat(albumIds).containsExactly(null, null)
    }

    @Test
    fun `does not offer to shuffle when it is not an album`() {
        // Arrange
        val state = album.copy(backStack = listOf(LibraryNode.Root(BrowseDimension.MUSIC)))

        // Act
        val albumId = state.shuffleAlbumId

        // Assert
        assertThat(albumId).isNull()
    }
}
