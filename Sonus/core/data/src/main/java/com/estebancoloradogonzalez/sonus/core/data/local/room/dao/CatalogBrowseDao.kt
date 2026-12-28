package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import kotlinx.coroutines.flow.Flow

/**
 * Read-only DAO for taxonomic navigation (`TRG-NAV-01`, [RF-12], blueprint §3). Every query is
 * observable (`Flow`) so any catalog mutation re-emits to the UI (SDD §4.1) and runs off the main
 * thread (Room, [CT-08]). It projects directly onto the domain read-models via column aliases; the
 * domain classes stay Room-agnostic.
 *
 * Invariants enforced in SQL: `MISSING` tracks are always excluded (Invariant 2); counts consider
 * only visible tracks; the `id = 1` sentinel rows are sorted last (their blank name is localized in
 * presentation, Invariant 4); album listing keys on `Album.artistId` (`[F-7]`). Absent metadata is
 * never inferred — nullable columns are projected as-is. Genres, artists, albums and the tracks of an album leave out
 * the `UNKNOWN` ones, also from the counts and the artwork (US-041 RN-04); the other lists, only when asked to.
 */
@Dao
interface CatalogBrowseDao {
    @Query(
        "SELECT t.id AS id, t.uri AS uri, t.title AS title, " +
            "t.artistId AS artistId, ar.name AS artistName, " +
            "t.albumId AS albumId, al.name AS albumName, " +
            "t.genreId AS genreId, g.name AS genreName, " +
            "t.contentType AS contentType, t.trackNumber AS trackNumber, " +
            "t.durationMs AS durationMs, t.hasEmbeddedArtwork AS hasEmbeddedArtwork, " +
            "t.availability AS availability, t.fileLastModifiedMs AS fileLastModifiedMs " +
            "FROM track t " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "JOIN genre g ON g.id = t.genreId " +
            "WHERE t.availability != 'MISSING' " +
            "AND (:contentType IS NULL OR t.contentType = :contentType) " +
            "AND (:genreId IS NULL OR t.genreId = :genreId) " +
            "AND (:artistId IS NULL OR t.artistId = :artistId) " +
            "AND (:isDefinedOnly = 0 OR t.contentType != 'UNKNOWN') " +
            "AND (:availability IS NULL OR t.availability = :availability) " +
            "AND (:textFilter IS NULL OR t.title LIKE '%' || :textFilter || '%' " +
            "OR ar.name LIKE '%' || :textFilter || '%' " +
            "OR al.name LIKE '%' || :textFilter || '%') " +
            TRACK_ORDER,
    )
    @Suppress("LongParameterList")
    fun browseTracks(
        contentType: ContentType?,
        genreId: Long?,
        artistId: Long?,
        availability: TrackAvailability?,
        textFilter: String?,
        sort: TrackSort,
        isDefinedOnly: Boolean,
    ): Flow<List<TrackView>>

    @Query(
        "SELECT t.id AS id, t.uri AS uri, t.title AS title, " +
            "t.artistId AS artistId, ar.name AS artistName, " +
            "t.albumId AS albumId, al.name AS albumName, " +
            "t.genreId AS genreId, g.name AS genreName, " +
            "t.contentType AS contentType, t.trackNumber AS trackNumber, " +
            "t.durationMs AS durationMs, t.hasEmbeddedArtwork AS hasEmbeddedArtwork, " +
            "t.availability AS availability, t.fileLastModifiedMs AS fileLastModifiedMs " +
            "FROM track t " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "JOIN genre g ON g.id = t.genreId " +
            "WHERE t.availability != 'MISSING' AND t.albumId = :albumId AND t.contentType != 'UNKNOWN' " +
            "AND (:availability IS NULL OR t.availability = :availability) " +
            "AND (:textFilter IS NULL OR t.title LIKE '%' || :textFilter || '%' " +
            "OR ar.name LIKE '%' || :textFilter || '%' " +
            "OR al.name LIKE '%' || :textFilter || '%') " +
            "ORDER BY t.trackNumber IS NULL, t.trackNumber ASC, t.title COLLATE NOCASE, t.id",
    )
    fun browseAlbumTracks(
        albumId: Long,
        availability: TrackAvailability?,
        textFilter: String?,
    ): Flow<List<TrackView>>

    /** In the order of the playlist, whatever the sort is (US-034 RN-07). */
    @Query(
        "SELECT t.id AS id, t.uri AS uri, t.title AS title, " +
            "t.artistId AS artistId, ar.name AS artistName, " +
            "t.albumId AS albumId, al.name AS albumName, " +
            "t.genreId AS genreId, g.name AS genreName, " +
            "t.contentType AS contentType, t.trackNumber AS trackNumber, " +
            "t.durationMs AS durationMs, t.hasEmbeddedArtwork AS hasEmbeddedArtwork, " +
            "t.availability AS availability, t.fileLastModifiedMs AS fileLastModifiedMs " +
            "FROM playlist_track pt " +
            "JOIN track t ON t.id = pt.trackId " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "JOIN genre g ON g.id = t.genreId " +
            "WHERE pt.playlistId = :playlistId AND t.availability != 'MISSING' " +
            "AND (:availability IS NULL OR t.availability = :availability) " +
            "AND (:textFilter IS NULL OR t.title LIKE '%' || :textFilter || '%' " +
            "OR ar.name LIKE '%' || :textFilter || '%' " +
            "OR al.name LIKE '%' || :textFilter || '%') " +
            "ORDER BY pt.position",
    )
    fun browsePlaylistTracks(
        playlistId: Long,
        availability: TrackAvailability?,
        textFilter: String?,
    ): Flow<List<TrackView>>

    @Query(
        "SELECT g.id AS id, g.name AS name, COUNT(t.id) AS trackCount " +
            "FROM genre g " +
            "JOIN track t ON t.genreId = g.id " +
            "WHERE t.availability != 'MISSING' AND t.contentType != 'UNKNOWN' " +
            "AND (:contentType IS NULL OR t.contentType = :contentType) " +
            "GROUP BY g.id, g.name " +
            "ORDER BY g.id = 1, g.name COLLATE NOCASE",
    )
    fun genres(contentType: ContentType?): Flow<List<GenreView>>

    @Query(
        "SELECT ar.id AS id, ar.name AS name, COUNT(t.id) AS trackCount " +
            "FROM artist ar " +
            "JOIN track t ON t.artistId = ar.id " +
            "WHERE t.availability != 'MISSING' AND t.contentType != 'UNKNOWN' " +
            "AND (:genreId IS NULL OR t.genreId = :genreId) " +
            "AND (:contentType IS NULL OR t.contentType = :contentType) " +
            "GROUP BY ar.id, ar.name " +
            "ORDER BY ar.id = 1, ar.name COLLATE NOCASE",
    )
    fun artists(
        genreId: Long?,
        contentType: ContentType?,
    ): Flow<List<ArtistView>>

    /** The artwork comes from the first track that has one, in the order of [browseAlbumTracks] (US-040 RN-02). */
    @Query(
        "SELECT al.id AS id, al.name AS name, al.artistId AS artistId, ar.name AS artistName, " +
            "art.uri AS artworkUri, art.fileLastModifiedMs AS artworkFileLastModifiedMs, " +
            "COUNT(t.id) AS trackCount " +
            "FROM album al " +
            "JOIN artist ar ON ar.id = al.artistId " +
            "JOIN track t ON t.albumId = al.id " +
            "LEFT JOIN track art ON art.id = (" +
            "SELECT tk.id FROM track tk WHERE tk.albumId = al.id AND al.id != 1 " +
            "AND tk.hasEmbeddedArtwork = 1 AND tk.availability != 'MISSING' AND tk.contentType != 'UNKNOWN' " +
            "ORDER BY tk.trackNumber IS NULL, tk.trackNumber ASC, tk.title COLLATE NOCASE, tk.id LIMIT 1) " +
            "WHERE t.availability != 'MISSING' AND t.contentType != 'UNKNOWN' " +
            "AND (:artistId IS NULL OR al.artistId = :artistId) " +
            "AND (:contentType IS NULL OR t.contentType = :contentType) " +
            "GROUP BY al.id, al.name, al.artistId, ar.name " +
            "ORDER BY al.id = 1, al.name COLLATE NOCASE",
    )
    fun albums(
        artistId: Long?,
        contentType: ContentType?,
    ): Flow<List<AlbumView>>

    /** By name and not by id, because the album may not exist yet, and with the tracks of `UNKNOWN` type (US-042). */
    @Query(
        "SELECT t.id AS trackId, t.trackNumber AS number, t.title AS title " +
            "FROM track t " +
            "JOIN album al ON al.id = t.albumId " +
            "JOIN artist ar ON ar.id = al.artistId " +
            "WHERE al.name = :albumName AND ar.name = :artistName AND t.availability != 'MISSING' " +
            "ORDER BY t.trackNumber IS NULL, t.trackNumber ASC, t.title COLLATE NOCASE, t.id",
    )
    fun albumNumbers(
        albumName: String,
        artistName: String,
    ): Flow<List<AlbumTrackNumber>>

    @Query("SELECT COUNT(*) = 0 FROM track WHERE availability != 'MISSING'")
    fun observeCatalogEmpty(): Flow<Boolean>
}
