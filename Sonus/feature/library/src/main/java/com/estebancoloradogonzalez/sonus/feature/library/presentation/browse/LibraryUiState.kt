package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/**
 * Immutable UI state of the library navigation screen (US-010/US-011). [backStack] is never empty; its
 * first entry is always the selected dimension [Root] and its last entry is the level currently shown.
 * The observed [content] re-emits on any catalog change (Escenario 13). [isCatalogEmpty] distinguishes
 * an empty catalog (Escenario 10) from a dimension with no matches (Escenario 11); [isLoading] is true
 * until the first content emission. [textFilter] is the raw text in the search field (US-011); while
 * [isSearchActive] the [content] is always a track list filtered across title/artist/album.
 * [activeSort] is the sort criterion of the flat track list (US-012), transient and never persisted
 * (CT-02); the album view keeps its own track-number ordering and ignores it.
 */
data class LibraryUiState(
    val backStack: List<LibraryNode> = listOf(LibraryNode.Root(BrowseDimension.GENRES)),
    val content: LibraryContent = LibraryContent.Genres(emptyList()),
    val isCatalogEmpty: Boolean = false,
    val isLoading: Boolean = true,
    val textFilter: String = "",
    val activeSort: TrackSort = TrackSort.TITLE_ASC,
) {
    val currentNode: LibraryNode get() = backStack.last()

    val selectedDimension: BrowseDimension get() = (backStack.first() as LibraryNode.Root).dimension

    val canNavigateUp: Boolean get() = backStack.size > 1

    val isSearchActive: Boolean get() = textFilter.isNotBlank()

    /** The playlists are on screen, so one can be created. With a text written there are only tracks (US-032 RN-08). */
    val canCreatePlaylist: Boolean get() = selectedDimension == BrowseDimension.PLAYLISTS && !isSearchActive

    /**
     * The [content] is still the one of the tab left behind, coming from the playlists or going to them. It is not
     * shown, so that neither says the other is empty (US-032 Scenario 7).
     */
    val isContentPending: Boolean
        get() =
            !isSearchActive &&
                (selectedDimension == BrowseDimension.PLAYLISTS) != (content is LibraryContent.Playlists)

    /**
     * Album that can be played shuffled, or `null` outside an album or until its tracks are loaded. It is offered
     * even if none of them can be played or matches the search (US-019 RN-10).
     */
    val shuffleAlbumId: Long?
        get() =
            (currentNode as? LibraryNode.AlbumTracks)
                ?.takeIf { !isLoading && content is LibraryContent.Tracks }
                ?.albumId
}

/**
 * Maps the current navigation node to the taxonomic scope of a [BrowseQuery], folding in [textFilter]
 * (US-011) and the [sort] criterion (US-012). A blank filter becomes `null` (no textual restriction,
 * Escenario 3/6). With an active filter the query intersects the node's taxonomic dimension with the
 * text (Escenario 4). The [sort] is carried on every flat track query; inside an album the data layer
 * keeps its own track-number ordering and ignores it (US-010 Escenario 6).
 */
internal fun LibraryNode.toBrowseQuery(
    textFilter: String?,
    sort: TrackSort,
): BrowseQuery {
    val filter = textFilter?.trim()?.ifBlank { null }
    return when (this) {
        is LibraryNode.Root ->
            when (dimension) {
                BrowseDimension.MUSIC -> BrowseQuery(contentType = ContentType.MUSIC, textFilter = filter, sort = sort)
                BrowseDimension.PODCASTS ->
                    BrowseQuery(contentType = ContentType.PODCAST, textFilter = filter, sort = sort)
                BrowseDimension.GENRES,
                BrowseDimension.ARTISTS,
                BrowseDimension.ALBUMS,
                BrowseDimension.PLAYLISTS,
                ->
                    BrowseQuery(textFilter = filter, sort = sort)
            }
        is LibraryNode.GenreArtists -> BrowseQuery(genreId = genreId, textFilter = filter, sort = sort)
        is LibraryNode.ArtistAlbums -> BrowseQuery(artistId = artistId, textFilter = filter, sort = sort)
        is LibraryNode.AlbumTracks -> BrowseQuery(albumId = albumId, textFilter = filter, sort = sort)
    }
}

/**
 * Place of the [playlist] in the list, or `null` when the content does not have it (yet). One just renamed is in the
 * list from before, so it is not there until it has its new name (US-033 Scenario 3).
 */
internal fun LibraryContent.indexOfPlaylist(playlist: PlaylistView?): Int? =
    (this as? LibraryContent.Playlists)
        ?.items
        ?.indexOf(playlist)
        ?.takeIf { it >= 0 }

/** Polymorphic content of the current navigation level. */
sealed interface LibraryContent {
    val isEmpty: Boolean

    data class Genres(val items: List<GenreView>) : LibraryContent {
        override val isEmpty: Boolean get() = items.isEmpty()
    }

    data class Artists(val items: List<ArtistView>) : LibraryContent {
        override val isEmpty: Boolean get() = items.isEmpty()
    }

    data class Albums(val items: List<AlbumView>) : LibraryContent {
        override val isEmpty: Boolean get() = items.isEmpty()
    }

    data class Playlists(val items: List<PlaylistView>) : LibraryContent {
        override val isEmpty: Boolean get() = items.isEmpty()
    }

    data class Tracks(val items: List<TrackView>) : LibraryContent {
        override val isEmpty: Boolean get() = items.isEmpty()
    }
}
