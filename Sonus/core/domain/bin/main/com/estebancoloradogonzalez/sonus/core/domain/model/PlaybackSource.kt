package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Context that defines the set of tracks and their base sequential order when building the Playback
 * Queue (`TRG-PLAY-01`, [RF-08]).
 *
 * Only the subtype required so far is declared; the hierarchy grows story by story (same convention as
 * `DomainError`). US-013 Slice A ships [Album] and US-034 [PlaylistRef]; `Artist`/`Genre`/`AdHoc` arrive in the
 * sibling stories (US-013b/c, multiple selection). Adding a subtype later breaks every non-`else`
 * `when` at compile time — which is the point.
 */
sealed interface PlaybackSource {
    /** All tracks of an album, in `trackNumber` order (US-013 Escenario 1). */
    data class Album(val albumId: Long) : PlaybackSource

    /** All tracks of a playlist, in the order of the Listener (US-034 Scenario 10). */
    data class PlaylistRef(val playlistId: PlaylistId) : PlaybackSource
}
