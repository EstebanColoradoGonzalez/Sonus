package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

/**
 * Top-level navigation dimensions offered at the library root (US-010 Escenario 1). [MUSIC] and
 * [PODCASTS] list tracks filtered by content type (Escenario 2/3); [GENRES]/[ARTISTS]/[ALBUMS] open
 * the taxonomic drill-down. [PLAYLISTS] lists the ones the Listener creates (US-032).
 */
enum class BrowseDimension {
    MUSIC,
    PODCASTS,
    GENRES,
    ARTISTS,
    ALBUMS,
    PLAYLISTS,
}
