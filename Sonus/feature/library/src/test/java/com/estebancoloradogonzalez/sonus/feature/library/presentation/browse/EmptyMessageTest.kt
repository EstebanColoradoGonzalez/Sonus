package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** What is told instead of each empty list (US-041). */
class EmptyMessageTest {
    private val genre = LibraryNode.GenreArtists(genreId = 10, "Rock")
    private val artist = LibraryNode.ArtistAlbums(artistId = 20, "Queen")
    private val album = LibraryNode.AlbumTracks(albumId = 30, "Opera")

    /** The tab of [dimension], or the level [opened] from it, without rows. */
    private fun empty(
        dimension: BrowseDimension,
        opened: LibraryNode? = null,
    ): LibraryUiState {
        val node = opened ?: LibraryNode.Root(dimension)
        val content =
            when (node) {
                is LibraryNode.GenreArtists -> LibraryContent.Artists(emptyList())
                is LibraryNode.ArtistAlbums -> LibraryContent.Albums(emptyList())
                is LibraryNode.AlbumTracks,
                is LibraryNode.PlaylistTracks,
                -> LibraryContent.Tracks(emptyList(), node.trackSource(TrackSort.TITLE_ASC))
                is LibraryNode.Root ->
                    when (dimension) {
                        BrowseDimension.GENRES -> LibraryContent.Genres(emptyList())
                        BrowseDimension.ARTISTS -> LibraryContent.Artists(emptyList())
                        BrowseDimension.ALBUMS -> LibraryContent.Albums(emptyList())
                        BrowseDimension.PLAYLISTS -> LibraryContent.Playlists(emptyList())
                        BrowseDimension.ALL,
                        BrowseDimension.MUSIC,
                        BrowseDimension.PODCASTS,
                        BrowseDimension.UNDEFINED,
                        -> LibraryContent.Tracks(emptyList(), node.trackSource(TrackSort.TITLE_ASC))
                    }
            }
        return LibraryUiState(listOfNotNull(LibraryNode.Root(dimension), opened), content, isLoading = false)
    }

    @Test
    fun `tells how to define tracks when no genre, artist or album has any`() {
        // Arrange (Scenario 13)
        val states = listOf(BrowseDimension.GENRES, BrowseDimension.ARTISTS, BrowseDimension.ALBUMS).map { empty(it) }

        // Act
        val messages = states.map { it.emptyMessageRes() }

        // Assert
        assertThat(messages.distinct()).containsExactly(R.string.library_empty_nothing_defined)
    }

    @Test
    fun `tells that every track is defined when the tab of the undefined ones is empty`() {
        // Arrange (QA-25)
        val state = empty(BrowseDimension.UNDEFINED)

        // Act
        val message = state.emptyMessageRes()

        // Assert
        assertThat(message).isEqualTo(R.string.library_empty_undefined)
    }

    @Test
    fun `tells that there are no tracks when the tab of a type is empty`() {
        // Arrange (QA-15)
        val states = listOf(empty(BrowseDimension.MUSIC), empty(BrowseDimension.PODCASTS))

        // Act
        val messages = states.map { it.emptyMessageRes() }

        // Assert
        assertThat(messages.distinct()).containsExactly(R.string.library_empty_tracks)
    }

    @Test
    fun `keeps the message of the level when an open genre, artist or album runs out of defined tracks`() {
        // Arrange (QA-05)
        val states =
            listOf(
                empty(BrowseDimension.GENRES, genre),
                empty(BrowseDimension.ARTISTS, artist),
                empty(BrowseDimension.ALBUMS, album),
            )

        // Act
        val messages = states.map { it.emptyMessageRes() }

        // Assert
        assertThat(messages)
            .containsExactly(
                R.string.library_empty_artists,
                R.string.library_empty_albums,
                R.string.library_empty_tracks,
            ).inOrder()
    }

    @Test
    fun `tells that the library is empty in every tab but the playlists when it has no tracks`() {
        // Arrange (QA-25)
        val states = BrowseDimension.entries.associateWith { empty(it).copy(isCatalogEmpty = true) }

        // Act
        val messages = states.mapValues { (_, state) -> state.emptyMessageRes() }

        // Assert
        assertThat(messages.filterValues { it != R.string.library_empty_catalog })
            .containsExactly(BrowseDimension.PLAYLISTS, R.string.library_empty_playlists)
    }

    @Test
    fun `tells that nothing was found when a search is active`() {
        // Arrange (QA-04)
        val states = BrowseDimension.entries.map { empty(it).copy(textFilter = "Bruma") }

        // Act
        val messages = states.map { it.emptyMessageRes() }

        // Assert
        assertThat(messages.distinct()).containsExactly(R.string.library_search_empty)
    }

    @Test
    fun `tells that the library is being updated except in the playlists when it is empty`() {
        // Arrange (US-044 Scenario 5)
        val states =
            listOf(BrowseDimension.ALL, BrowseDimension.GENRES, BrowseDimension.PLAYLISTS)
                .map { empty(it).copy(isCatalogEmpty = true, isUpdating = true) }

        // Act
        val messages = states.map { it.emptyMessageRes() }

        // Assert
        assertThat(messages.take(2).distinct()).containsExactly(R.string.library_updating)
        assertThat(messages.last()).isNotEqualTo(R.string.library_updating)
    }
}
