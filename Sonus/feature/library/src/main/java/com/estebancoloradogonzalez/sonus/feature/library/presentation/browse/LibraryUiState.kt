package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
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
 * (CT-02); the album view keeps its own track-number ordering and ignores it, and so does a playlist with its own.
 * [contentNode] is the level the [content] belongs to, and [contentOrder] its search and sort. They lag behind the
 * current ones until it is loaded. [isUpdating] tells that the library is being updated by itself, which is only told
 * while it is empty (US-044).
 */
data class LibraryUiState(
    val backStack: List<LibraryNode> = listOf(LibraryNode.Root(BrowseDimension.INITIAL)),
    val content: LibraryContent = LibraryContent.Tracks(emptyList(), source = null),
    val isCatalogEmpty: Boolean = false,
    val isLoading: Boolean = true,
    val textFilter: String = "",
    val activeSort: TrackSort = TrackSort.TITLE_ASC,
    val contentNode: LibraryNode = backStack.last(),
    val contentOrder: ContentOrder = ContentOrder(),
    val isUpdating: Boolean = false,
) {
    val currentNode: LibraryNode get() = backStack.last()

    val selectedDimension: BrowseDimension get() = (backStack.first() as LibraryNode.Root).dimension

    val canNavigateUp: Boolean get() = backStack.size > 1

    val isSearchActive: Boolean get() = textFilter.isNotBlank()

    /** The playlists are on screen, so one can be created. With a text written there are only tracks (US-032 RN-08). */
    val canCreatePlaylist: Boolean
        get() = currentNode == LibraryNode.Root(BrowseDimension.PLAYLISTS) && !isSearchActive

    /**
     * The [content] is still the one of the level left behind, coming from the playlists or one of them, or going to
     * them. It is not shown, so that none says that another is empty (US-032 Scenario 7, US-034 Scenario 9).
     */
    val isContentPending: Boolean
        get() {
            val shownPlaylistId = (content as? LibraryContent.PlaylistTracks)?.playlistId
            val isAnotherPlaylist = shownPlaylistId != (currentNode as? LibraryNode.PlaylistTracks)?.playlistId
            val showsPlaylists = content is LibraryContent.Playlists
            return isAnotherPlaylist || (!isSearchActive && canCreatePlaylist != showsPlaylists)
        }

    /**
     * The playlist on screen, when its tracks can be reordered: all of them are seen, and there are two or more (US-036
     * RN-06). After clearing a search, that is not until the whole list is back.
     */
    val reorderablePlaylist: LibraryContent.PlaylistTracks?
        get() =
            (content as? LibraryContent.PlaylistTracks)
                ?.takeIf { !isSearchActive && !isContentPending }
                ?.takeIf { !it.isSearchResult && it.items.size > 1 }

    /**
     * Genre, artist, album or playlist that can be played shuffled, or `null` in the tabs, until its tracks are loaded
     * or in an empty playlist (US-034 Scenario 9). It is offered even if none of them can be played or matches the
     * search (US-019 RN-10, US-045 RN-08).
     */
    val shuffleSource: PlaybackSource?
        get() =
            currentNode
                .trackSource(activeSort)
                .takeIf { canNavigateUp && !isLoading && !isContentPending && content.canBeShuffled }
}

/**
 * Maps the current navigation node to the taxonomic scope of a [BrowseQuery], folding in [textFilter]
 * (US-011) and the [sort] criterion (US-012). A blank filter becomes `null` (no textual restriction,
 * Escenario 3/6). With an active filter the query intersects the node's taxonomic dimension with the
 * text (Escenario 4). The [sort] is carried on every flat track query; inside an album the data layer
 * keeps its own track-number ordering and ignores it (US-010 Scenario 6), as inside a playlist (US-034 RN-07).
 * Searching from the genres, artists or albums, at any level, leaves out the tracks without a type (US-041 RN-02).
 */
internal fun LibraryNode.toBrowseQuery(
    textFilter: String?,
    sort: TrackSort,
): BrowseQuery {
    val filter = textFilter?.trim()?.ifBlank { null }
    return when (this) {
        is LibraryNode.Root ->
            when (dimension) {
                BrowseDimension.ALL,
                BrowseDimension.PLAYLISTS,
                ->
                    BrowseQuery(textFilter = filter, sort = sort)
                BrowseDimension.MUSIC -> BrowseQuery(contentType = ContentType.MUSIC, textFilter = filter, sort = sort)
                BrowseDimension.PODCASTS ->
                    BrowseQuery(contentType = ContentType.PODCAST, textFilter = filter, sort = sort)
                BrowseDimension.UNDEFINED ->
                    BrowseQuery(contentType = ContentType.UNKNOWN, textFilter = filter, sort = sort)
                BrowseDimension.GENRES,
                BrowseDimension.ARTISTS,
                BrowseDimension.ALBUMS,
                ->
                    BrowseQuery(textFilter = filter, sort = sort, isDefinedOnly = true)
            }
        is LibraryNode.GenreTracks ->
            BrowseQuery(genreId = genreId, textFilter = filter, sort = sort, isDefinedOnly = true)
        is LibraryNode.ArtistTracks ->
            BrowseQuery(artistId = artistId, textFilter = filter, sort = sort, isDefinedOnly = true)
        is LibraryNode.AlbumTracks -> BrowseQuery(albumId = albumId, textFilter = filter, sort = sort)
        is LibraryNode.PlaylistTracks -> BrowseQuery(playlistId = playlistId, textFilter = filter, sort = sort)
    }
}

/**
 * Place of the [playlist] in the list, or `null` when the content does not have it (yet). One just renamed is in the
 * list from before, so it is not there until it has its new name (US-033 Scenario 3). How many tracks it has is not
 * compared, as it may change meanwhile.
 */
internal fun LibraryContent.indexOfPlaylist(playlist: PlaylistView?): Int? =
    (this as? LibraryContent.Playlists)
        ?.items
        ?.indexOfFirst { it.id == playlist?.id && it.name == playlist.name }
        ?.takeIf { it >= 0 }

/** Polymorphic content of the current navigation level. */
sealed interface LibraryContent {
    val isEmpty: Boolean

    /** There are tracks to shuffle at this level, even if a search shows none of them. */
    val canBeShuffled: Boolean get() = false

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

    /** Content that is a list of tracks, wherever they come from. */
    sealed interface TrackList : LibraryContent {
        val items: List<TrackView>

        /** What is played when one of [items] is tapped, or `null` when they do not answer. */
        val source: PlaybackSource?

        override val isEmpty: Boolean get() = items.isEmpty()
    }

    data class Tracks(
        override val items: List<TrackView>,
        override val source: PlaybackSource?,
    ) : TrackList {
        override val canBeShuffled: Boolean get() = true
    }

    /**
     * Tracks of a playlist, in its order (US-034). When it [isSearchResult], [items] are only the ones that match the
     * search. [isPlaylistEmpty] tells whether it has none at all.
     */
    data class PlaylistTracks(
        val playlistId: PlaylistId,
        override val items: List<TrackView>,
        val isPlaylistEmpty: Boolean,
        val isSearchResult: Boolean = false,
    ) : TrackList {
        override val source: PlaybackSource get() = PlaybackSource.PlaylistRef(playlistId)

        override val canBeShuffled: Boolean get() = !isPlaylistEmpty
    }
}
