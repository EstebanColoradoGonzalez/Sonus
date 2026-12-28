package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Intersection of taxonomic filters for the catalog track view (`TRG-NAV-01`, [RF-12]). Every `null`
 * field means "no restriction on that dimension". `MISSING` tracks are always excluded regardless of
 * [availability] (Invariant 2); [availability] further narrows the visible set (e.g. only `AVAILABLE`).
 *
 * US-010 covers the objective dimensions. [textFilter] adds the free-text filter (US-011) that
 * intersects the taxonomic filters, matching the track title, artist name or album name (`null` /
 * blank = no textual restriction). [sort] carries the sort criterion (US-012, `TRG-NAV-01`); it
 * applies to the flat track list and defaults to [TrackSort.TITLE_ASC]. Inside a single album the Room
 * layer keeps its own track-number ordering (US-010 Scenario 6) and ignores [sort]. Inside a playlist it keeps the one
 * of the playlist, and ignores [sort] and the taxonomic filters (US-034 RN-07).
 *
 * [isDefinedOnly] leaves out the tracks whose type is [ContentType.UNKNOWN] (US-041 RN-02). Inside an album they are
 * always left out, and inside a playlist they never are (US-041 RN-05).
 */
data class BrowseQuery(
    val contentType: ContentType? = null,
    val genreId: Long? = null,
    val artistId: Long? = null,
    val albumId: Long? = null,
    val playlistId: PlaylistId? = null,
    val availability: TrackAvailability? = null,
    val textFilter: String? = null,
    val sort: TrackSort = TrackSort.TITLE_ASC,
    val isDefinedOnly: Boolean = false,
)
