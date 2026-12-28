package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

/**
 * Top-level navigation dimensions offered at the library root (US-010 Scenario 1), in the order of their tabs. [ALL]
 * lists every track, and [MUSIC], [PODCASTS] and [UNDEFINED] the ones of a content type (Scenario 2/3, US-041):
 * the four of them can be played. [GENRES]/[ARTISTS]/[ALBUMS] open into their tracks (US-045). [PLAYLISTS] lists the
 * ones the Listener creates (US-032).
 */
enum class BrowseDimension {
    ALL,
    MUSIC,
    PODCASTS,
    UNDEFINED,
    GENRES,
    ARTISTS,
    ALBUMS,
    PLAYLISTS,
    ;

    companion object {
        /** The one Sonus opens on (US-041 RN-01). */
        val INITIAL = ALL
    }
}
