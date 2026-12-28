package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Context that defines the set of tracks and their base sequential order when building the Playback
 * Queue (`TRG-PLAY-01`, [RF-08]).
 *
 * Only the subtype required so far is declared; the hierarchy grows story by story (same convention as
 * `DomainError`). US-013 Slice A ships [Album], US-034 [PlaylistRef], US-041 [Library] and US-045 [Genre]
 * and [Artist]; `AdHoc` arrives with multiple selection. Adding a subtype later breaks every non-`else` `when` at
 * compile time — which is the point.
 */
sealed interface PlaybackSource {
    /** The tracks of an album whose type is defined, in `trackNumber` order (US-013 Scenario 1, US-041 RN-04). */
    data class Album(val albumId: Long) : PlaybackSource

    /** The tracks of a genre whose type is defined, as the Listener has [sort]ed them (US-045). */
    data class Genre(val genreId: Long, val sort: TrackSort) : PlaybackSource

    /** The tracks of an artist whose type is defined, as the Listener has [sort]ed them (US-045). */
    data class Artist(val artistId: Long, val sort: TrackSort) : PlaybackSource

    /** All tracks of a playlist, in the order of the Listener (US-034 Scenario 10). */
    data class PlaylistRef(val playlistId: PlaylistId) : PlaybackSource

    /** All tracks of a type, or of the whole library without it, as the Listener has [sort]ed them (US-041). */
    data class Library(val contentType: ContentType?, val sort: TrackSort) : PlaybackSource
}
