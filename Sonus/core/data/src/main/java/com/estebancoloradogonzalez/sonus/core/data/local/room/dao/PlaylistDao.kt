package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaylistTrackCrossRef
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import kotlinx.coroutines.flow.Flow

/** Room DAO for the `playlist` and `playlist_track` tables (blueprint §3, C-03). */
@Suppress("TooManyFunctions") // Every write of the playlists and the queries they are made of.
@Dao
interface PlaylistDao {
    /**
     * In order of creation: the domain sorts by name, as SQLite cannot do it like that (US-032 RN-04). `MISSING` tracks
     * do not count (US-034 RN-11).
     */
    @Query(
        "SELECT p.id AS id, p.name AS name, COUNT(t.id) AS trackCount " +
            "FROM playlist p " +
            "LEFT JOIN playlist_track pt ON pt.playlistId = p.id " +
            "LEFT JOIN track t ON t.id = pt.trackId AND t.availability != 'MISSING' " +
            "GROUP BY p.id, p.name " +
            "ORDER BY p.id ASC",
    )
    fun observeAll(): Flow<List<PlaylistView>>

    @Insert
    suspend fun insert(playlist: Playlist): Long

    /** Returns how many playlists changed: none when it does not exist (US-033). */
    @Query("UPDATE playlist SET name = :name, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun rename(
        id: Long,
        name: String,
        updatedAtMs: Long,
    ): Int

    @Query("SELECT EXISTS(SELECT 1 FROM playlist WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    /** Place after the last track. There may be gaps before it (US-034 Scenario 14, US-035 RN-05). */
    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM playlist_track WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    /** Returns -1, changing nothing, when the playlist already has the track (US-034 RN-04). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(place: PlaylistTrackCrossRef): Long

    /** Returns how many tracks were taken out: none when the playlist does not have it (US-035 RN-07). */
    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deleteTrack(
        playlistId: Long,
        trackId: Long,
    ): Int

    /** All of them in order, also the `MISSING` ones, which are not seen (US-036 RN-07). */
    @Query("SELECT * FROM playlist_track WHERE playlistId = :playlistId ORDER BY position")
    suspend fun getTracks(playlistId: Long): List<PlaylistTrackCrossRef>

    @Query(
        "SELECT pt.trackId FROM playlist_track pt " +
            "JOIN track t ON t.id = pt.trackId " +
            "WHERE pt.playlistId = :playlistId AND t.availability = 'MISSING'",
    )
    suspend fun getMissingTrackIds(playlistId: Long): List<Long>

    /** Moves every track to a negative position, which none keeps outside a transaction: they are unique. */
    @Query("UPDATE playlist_track SET position = -1 - position WHERE playlistId = :playlistId")
    suspend fun releasePositions(playlistId: Long)

    @Update
    suspend fun updateTracks(places: List<PlaylistTrackCrossRef>)

    @Query("UPDATE playlist SET updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateDate(
        id: Long,
        updatedAtMs: Long,
    )

    /** Its places go with it, by cascade. Returns how many were deleted: none when it does not exist (US-037). */
    @Query("DELETE FROM playlist WHERE id = :id")
    suspend fun delete(id: Long): Int

    /** Playlists that have the track (US-038 RN-13). */
    @Query("SELECT COUNT(DISTINCT playlistId) FROM playlist_track WHERE trackId = :trackId")
    suspend fun countByTrack(trackId: Long): Int

    /** Playlists with a visible track of the source folder (removal impact, US-034 Scenario 15). */
    @Query(
        "SELECT COUNT(DISTINCT pt.playlistId) FROM playlist_track pt " +
            "JOIN track t ON t.id = pt.trackId " +
            "WHERE t.sourceFolderId = :sourceFolderId AND t.availability != 'MISSING'",
    )
    suspend fun countBySourceFolder(sourceFolderId: Long): Int
}
