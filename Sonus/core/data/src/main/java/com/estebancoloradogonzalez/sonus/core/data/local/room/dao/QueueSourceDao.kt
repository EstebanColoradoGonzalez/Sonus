package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort

/**
 * Read-only DAO that resolves the tracks of a playback context in its base sequential order
 * (`TRG-PLAY-01`). Projects directly onto the domain [ResolvedTrack] read-model. Returns every track
 * except `MISSING` (Invariant 2) — including `UNSUPPORTED`, so the queue is complete and the engine
 * skips the unplayable ones when reached ([RF-09]). US-013 Slice A resolves the Album context,
 * US-034 the one of a playlist, US-041 the ones of the library and US-045 the ones of a genre and of an artist.
 */
@Dao
interface QueueSourceDao {
    /** The same tracks as [CatalogBrowseDao.browseAlbumTracks], in the same order. */
    @Query(
        "SELECT t.id AS trackId, t.availability AS availability, t.contentType AS contentType " +
            "FROM track t " +
            "WHERE t.albumId = :albumId AND t.availability != 'MISSING' AND t.contentType != 'UNKNOWN' " +
            "ORDER BY t.trackNumber IS NULL, t.trackNumber ASC, t.title COLLATE NOCASE, t.id",
    )
    suspend fun albumTracks(albumId: Long): List<ResolvedTrack>

    @Query(
        "SELECT t.id AS trackId, t.availability AS availability, t.contentType AS contentType " +
            "FROM playlist_track pt " +
            "JOIN track t ON t.id = pt.trackId " +
            "WHERE pt.playlistId = :playlistId AND t.availability != 'MISSING' " +
            "ORDER BY pt.position",
    )
    suspend fun playlistTracks(playlistId: Long): List<ResolvedTrack>

    /** All tracks of [contentType], or of any without it, in the order of [CatalogBrowseDao.browseTracks]. */
    @Query(
        "SELECT t.id AS trackId, t.availability AS availability, t.contentType AS contentType " +
            "FROM track t " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "WHERE t.availability != 'MISSING' " +
            "AND (:contentType IS NULL OR t.contentType = :contentType) " +
            TRACK_ORDER,
    )
    suspend fun libraryTracks(
        contentType: ContentType?,
        sort: TrackSort,
    ): List<ResolvedTrack>

    /** The tracks of the genre whose type is defined, in the order of [CatalogBrowseDao.browseTracks]. */
    @Query(
        "SELECT t.id AS trackId, t.availability AS availability, t.contentType AS contentType " +
            "FROM track t " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "WHERE t.genreId = :genreId AND t.availability != 'MISSING' AND t.contentType != 'UNKNOWN' " +
            TRACK_ORDER,
    )
    suspend fun genreTracks(
        genreId: Long,
        sort: TrackSort,
    ): List<ResolvedTrack>

    /** The tracks of the artist whose type is defined, in the order of [CatalogBrowseDao.browseTracks]. */
    @Query(
        "SELECT t.id AS trackId, t.availability AS availability, t.contentType AS contentType " +
            "FROM track t " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "WHERE t.artistId = :artistId AND t.availability != 'MISSING' AND t.contentType != 'UNKNOWN' " +
            TRACK_ORDER,
    )
    suspend fun artistTracks(
        artistId: Long,
        sort: TrackSort,
    ): List<ResolvedTrack>
}
