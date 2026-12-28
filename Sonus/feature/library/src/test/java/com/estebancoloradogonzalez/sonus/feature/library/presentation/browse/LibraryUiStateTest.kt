package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort.ALBUM_ASC
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LibraryUiStateTest {
    private val album =
        LibraryUiState(
            backStack =
                listOf(LibraryNode.Root(BrowseDimension.ALBUMS), LibraryNode.AlbumTracks(albumId = 30, "Opera")),
            content = LibraryContent.Tracks(emptyList(), source = null),
            isLoading = false,
        )
    private val playlists =
        LibraryUiState(
            backStack = listOf(LibraryNode.Root(BrowseDimension.PLAYLISTS)),
            content = LibraryContent.Playlists(emptyList()),
            isLoading = false,
        )
    private val playlist =
        playlists.copy(
            backStack = playlists.backStack + LibraryNode.PlaylistTracks(playlistId = 50, "Soledad"),
            content = LibraryContent.PlaylistTracks(playlistId = 50, items = emptyList(), isPlaylistEmpty = false),
        )
    private val emptyPlaylist =
        playlist.copy(content = LibraryContent.PlaylistTracks(50, items = emptyList(), isPlaylistEmpty = true))

    @Test
    fun `offers to shuffle the album when its tracks are loaded`() {
        // Arrange
        val state = album

        // Act
        val source = state.shuffleSource

        // Assert
        assertThat(source).isEqualTo(PlaybackSource.Album(30))
    }

    @Test
    fun `offers to shuffle the album when the search finds nothing`() {
        // Arrange
        val state = album.copy(textFilter = "zzz")

        // Act
        val source = state.shuffleSource

        // Assert
        assertThat(source).isEqualTo(PlaybackSource.Album(30))
    }

    @Test
    fun `offers to shuffle the genre or the artist in the order chosen when the search finds nothing`() {
        // Arrange (US-045 QA-18)
        val states =
            listOf(LibraryNode.GenreTracks(genreId = 10, "Rock"), LibraryNode.ArtistTracks(artistId = 20, "Queen"))
                .map { album.copy(listOf(album.backStack.first(), it), textFilter = "zzz", activeSort = ALBUM_ASC) }

        // Act
        val sources = states.map { it.shuffleSource }

        // Assert
        assertThat(sources)
            .containsExactly(PlaybackSource.Genre(10, ALBUM_ASC), PlaybackSource.Artist(20, ALBUM_ASC))
            .inOrder()
    }

    @Test
    fun `does not offer to shuffle when the tracks are not loaded yet`() {
        // Arrange
        val states = listOf(album.copy(isLoading = true), album.copy(content = LibraryContent.Albums(emptyList())))

        // Act
        val sources = states.map { it.shuffleSource }

        // Assert
        assertThat(sources).containsExactly(null, null)
    }

    @Test
    fun `does not offer to shuffle when it is a tab`() {
        // Arrange (US-041, out of scope)
        val states = BrowseDimension.entries.map { album.copy(backStack = listOf(LibraryNode.Root(it))) }

        // Act
        val sources = states.mapNotNull { it.shuffleSource }

        // Assert
        assertThat(sources).isEmpty()
    }

    @Test
    fun `lists the tabs in their order when the library is shown`() {
        // Arrange (US-041 QA-01)
        val dimensions = BrowseDimension.entries

        // Act
        val tabs = dimensions.map { it.name }

        // Assert
        assertThat(tabs)
            .containsExactly("ALL", "MUSIC", "PODCASTS", "UNDEFINED", "GENRES", "ARTISTS", "ALBUMS", "PLAYLISTS")
            .inOrder()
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
        val state = playlists.copy(textFilter = "zzz", content = LibraryContent.Tracks(emptyList(), source = null))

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

    @Test
    fun `finds the place of the playlist when it has other tracks since it was saved`() {
        // Arrange (US-034)
        val saved = PlaylistViewBuilder().build()
        val list = LibraryContent.Playlists(listOf(PlaylistViewBuilder().withTrackCount(3).build()))

        // Act
        val place = list.indexOfPlaylist(saved)

        // Assert
        assertThat(place).isEqualTo(0)
    }

    @Test
    fun `offers to shuffle the playlist when it has tracks even if the search finds none`() {
        // Arrange (US-034 QA-10, QA-15)
        val states = listOf(playlist, playlist.copy(textFilter = "xyz"))
        val emptyStates = listOf(emptyPlaylist, emptyPlaylist.copy(textFilter = "a"))

        // Act
        val sources = states.map { it.shuffleSource }
        val emptySources = emptyStates.map { it.shuffleSource }

        // Assert
        assertThat(sources.distinct()).containsExactly(PlaybackSource.PlaylistRef(50))
        assertThat(emptySources).containsExactly(null, null)
    }

    @Test
    fun `can create a playlist only in their list when one of them is opened`() {
        // Arrange (US-034 QA-09)
        val states = listOf(playlists, playlist, playlist.copy(textFilter = "a"))

        // Act
        val canCreate = states.map { it.canCreatePlaylist }

        // Assert
        assertThat(canCreate).containsExactly(true, false, false).inOrder()
    }

    @Test
    fun `waits for its own content when opening a playlist or leaving it`() {
        // Arrange (US-034 QA-10)
        val opening = playlist.copy(content = playlists.content)
        val another = playlist.copy(backStack = playlists.backStack + LibraryNode.PlaylistTracks(51, "Ánimo"))
        val leaving = playlists.copy(content = playlist.content)
        val leavingWithSearch = leaving.copy(textFilter = "zeta")

        // Act
        val pending = listOf(opening, another, leaving, leavingWithSearch).map { it.isContentPending }
        val pendingInside = listOf(playlist, emptyPlaylist, playlist.copy(textFilter = "a")).map { it.isContentPending }

        // Assert
        assertThat(pending.distinct()).containsExactly(true)
        assertThat(pendingInside.distinct()).containsExactly(false)
    }
}
