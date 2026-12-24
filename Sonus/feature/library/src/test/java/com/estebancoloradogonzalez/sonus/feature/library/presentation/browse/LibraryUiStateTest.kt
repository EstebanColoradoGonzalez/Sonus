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
    private val playlists =
        LibraryUiState(
            backStack = listOf(LibraryNode.Root(BrowseDimension.PLAYLISTS)),
            content = LibraryContent.Playlists(emptyList()),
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

    @Test
    fun `waits for its own content when coming to the playlists or leaving them`() {
        // Arrange (US-032 Scenario 7, QA-18)
        val coming = playlists.copy(content = LibraryContent.Genres(emptyList()))
        val leaving = playlists.copy(backStack = listOf(LibraryNode.Root(BrowseDimension.ALBUMS)))

        // Act
        val pending = listOf(coming, leaving, playlists).map { it.isContentPending }

        // Assert
        assertThat(pending).containsExactly(true, true, false).inOrder()
    }

    @Test
    fun `does not wait for the playlists when searching in their tab`() {
        // Arrange
        val state = playlists.copy(textFilter = "zzz", content = LibraryContent.Tracks(emptyList()))

        // Act
        val isPending = state.isContentPending

        // Assert
        assertThat(isPending).isFalse()
    }

    @Test
    fun `finds the place of the new playlist only when the list has it`() {
        // Arrange (US-032 Scenario 1)
        val (first, second, missing) = listOf(2L, 1L, 3L).map { PlaylistViewBuilder().withId(it).build() }
        val list = LibraryContent.Playlists(listOf(first, second))

        // Act
        val places = listOf(list, album.content).map { it.indexOfPlaylist(second) } + list.indexOfPlaylist(missing)

        // Assert
        assertThat(places).containsExactly(1, null, null).inOrder()
    }

    @Test
    fun `finds the place of the renamed playlist only when the list has its new name`() {
        // Arrange (US-033 QA-03)
        val other = PlaylistViewBuilder().withId(1).withName("Lista 02").build()
        val before = PlaylistViewBuilder().withId(2).withName("Lista 01").build()
        val renamed = before.copy(name = "Zamba")
        val lists = listOf(listOf(before, other), listOf(other, renamed)).map { LibraryContent.Playlists(it) }

        // Act
        val places = lists.map { it.indexOfPlaylist(renamed) }

        // Assert
        assertThat(places).containsExactly(null, 1).inOrder()
    }
}
