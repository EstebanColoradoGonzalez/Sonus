package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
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

    /**
     * Makes the queue play in the order of [ids] (`[F-3]`), which lists all of it; an id that is no longer in the
     * queue is ignored. `playbackPosition` is unique, so every row leaves its position before any takes a new one.
     */
    @Transaction
    suspend fun reorderPlayback(ids: List<Long>) {
        ids.forEach { releasePlaybackPosition(it) }
        ids.forEachIndexed { position, id -> updatePlaybackPosition(id, position) }
    }

    /** Moves the row to a negative position, which none keeps outside [reorderPlayback]. */
    @Query("UPDATE queue_item SET playbackPosition = -1 - playbackPosition WHERE id = :id")
    suspend fun releasePlaybackPosition(id: Long)

    @Query("UPDATE queue_item SET playbackPosition = :position WHERE id = :id")
    suspend fun updatePlaybackPosition(
        id: Long,
        position: Int,
    )

    @Query("SELECT COUNT(*) FROM queue_item")
    suspend fun count(): Int
}
