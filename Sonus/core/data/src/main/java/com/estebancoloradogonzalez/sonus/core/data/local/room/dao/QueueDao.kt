package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem

/**
 * DAO for the active Playback Queue (`queue_item`, blueprint §3 C-03). The whole replace/rebuild runs
 * inside a single Room transaction driven by `SessionRepositoryImpl` (Escenario 7): [clear] then
 * [insertAll], whose returned row ids let the caller point `PlaybackState` at the start position
 * (`[F-2]`). Reads come back ordered by `playbackPosition` — the effective order (`[F-3]`).
 */
@Dao
interface QueueDao {
    @Query("DELETE FROM queue_item")
    suspend fun clear()

    /** Inserts the rebuilt queue; the returned ids follow the [items] order. */
    @Insert
    suspend fun insertAll(items: List<QueueItem>): List<Long>

    @Query("SELECT * FROM queue_item ORDER BY playbackPosition ASC")
    suspend fun getAllByPlaybackOrder(): List<QueueItem>

    @Query("SELECT COUNT(*) FROM queue_item")
    suspend fun count(): Int
}
