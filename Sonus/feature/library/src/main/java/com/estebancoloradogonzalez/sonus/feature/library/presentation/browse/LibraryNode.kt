package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId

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

/** What is played from this level, whole and in its order, or `null` when nothing can be played from it. */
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
