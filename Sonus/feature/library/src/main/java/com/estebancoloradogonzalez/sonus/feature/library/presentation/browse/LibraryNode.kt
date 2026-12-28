package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort

/**
 * A single level of the taxonomic navigation stack. [Root] is the selected dimension tab; the drill
 * nodes carry the raw dimension name (blank for the `id = 1` sentinel) for the breadcrumb, resolved to
 * a localized label only when rendered (Invariant 4). The hierarchy is Genre → Artist → Album →
 * Tracks (US-010 Scenarios 4/5/6). A playlist opens straight into its tracks (US-034 Scenario 8).
 */
sealed interface LibraryNode {
    data class Root(val dimension: BrowseDimension) : LibraryNode

    data class GenreArtists(val genreId: Long, val genreName: String) : LibraryNode

    data class ArtistAlbums(val artistId: Long, val artistName: String) : LibraryNode

    data class AlbumTracks(val albumId: Long, val albumName: String) : LibraryNode

    data class PlaylistTracks(val playlistId: PlaylistId, val playlistName: String) : LibraryNode
}

/** Row that groups the tracks without an album. */
private const val NO_ALBUM_ID = 1L

/** Album of this level whose artwork can be changed, or `null` outside one and in "Sin álbum" (US-043 RN-10). */
internal val LibraryNode.artworkAlbumId: Long?
    get() = (this as? LibraryNode.AlbumTracks)?.albumId?.takeIf { it != NO_ALBUM_ID }

/**
 * Album or playlist of this level, which can be played whole, also shuffled, or `null` outside them. The tabs of tracks
 * are only played by tapping one: see [trackSource].
 */
internal val LibraryNode.playbackSource: PlaybackSource?
    get() =
        when (this) {
            is LibraryNode.Root,
            is LibraryNode.GenreArtists,
            is LibraryNode.ArtistAlbums,
            -> null
            is LibraryNode.AlbumTracks -> PlaybackSource.Album(albumId)
            is LibraryNode.PlaylistTracks -> PlaybackSource.PlaylistRef(playlistId)
        }

/**
 * What is played when a track of the list of this level is tapped, whole and in the order of [sort] if it follows it,
 * or `null` when nothing is. A search does not change it (US-041 Scenario 7).
 */
internal fun LibraryNode.trackSource(sort: TrackSort): PlaybackSource? =
    if (this is LibraryNode.Root) dimension.trackSource(sort) else playbackSource

private fun BrowseDimension.trackSource(sort: TrackSort): PlaybackSource? =
    when (this) {
        BrowseDimension.ALL -> PlaybackSource.Library(contentType = null, sort)
        BrowseDimension.MUSIC -> PlaybackSource.Library(ContentType.MUSIC, sort)
        BrowseDimension.PODCASTS -> PlaybackSource.Library(ContentType.PODCAST, sort)
        BrowseDimension.UNDEFINED -> PlaybackSource.Library(ContentType.UNKNOWN, sort)
        BrowseDimension.GENRES,
        BrowseDimension.ARTISTS,
        BrowseDimension.ALBUMS,
        BrowseDimension.PLAYLISTS,
        -> null
    }
