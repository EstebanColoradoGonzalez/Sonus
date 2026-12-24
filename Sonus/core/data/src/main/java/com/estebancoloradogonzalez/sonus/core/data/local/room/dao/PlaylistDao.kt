package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaylistTrackCrossRef
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import kotlinx.coroutines.flow.Flow

/** Room DAO for the `playlist` and `playlist_track` tables (blueprint §3, C-03). */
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

    @Query("UPDATE playlist SET updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateDate(
        id: Long,
        updatedAtMs: Long,
    )

    /** Playlists with a visible track of the source folder (removal impact, US-034 Scenario 15). */
    @Query(
        "SELECT COUNT(DISTINCT pt.playlistId) FROM playlist_track pt " +
            "JOIN track t ON t.id = pt.trackId " +
            "WHERE t.sourceFolderId = :sourceFolderId AND t.availability != 'MISSING'",
    )
    suspend fun countBySourceFolder(sourceFolderId: Long): Int
}
