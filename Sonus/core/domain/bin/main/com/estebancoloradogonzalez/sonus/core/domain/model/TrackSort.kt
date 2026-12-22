package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Sort criterion applied to the catalog track list (`TRG-NAV-01`, [RF-12], US-012). It is a retrieval
 * instruction of the [BrowseQuery], resolved as an indexed `ORDER BY` in Room ([RNF-01]), never an
 * in-memory reorder of the loaded list. Persisted by stable name, never by ordinal; it is transient
 * navigation state and is never stored between sessions (CT-02 / [RNF-07], Invariant 3).
 *
 * Tracks whose relevant field is absent (blank `id = 1` sentinel artist/album, `NULL` title or track
 * number) are placed consistently last in ascending criteria and first in descending ones, without
 * inventing data to sort by (Invariant 4). [TITLE_ASC] is the business default.
 */
enum class TrackSort {
    TITLE_ASC,
    TITLE_DESC,
    ALBUM_ASC,
    ARTIST_ASC,
    DATE_ADDED_DESC,
    TRACK_NUMBER_ASC,
}
