package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import kotlinx.coroutines.flow.Flow

/** Room DAO for the `playlist` table (blueprint §3, C-03). */
@Dao
interface PlaylistDao {
    /** In order of creation: the domain sorts by name, as SQLite cannot do it like that (US-032 RN-04). */
    @Query("SELECT * FROM playlist ORDER BY id ASC")
    fun observeAll(): Flow<List<Playlist>>

    @Insert
    suspend fun insert(playlist: Playlist): Long

    /** Returns how many playlists changed: none when it does not exist (US-033). */
    @Query("UPDATE playlist SET name = :name, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun rename(
        id: Long,
        name: String,
        updatedAtMs: Long,
    ): Int
}
