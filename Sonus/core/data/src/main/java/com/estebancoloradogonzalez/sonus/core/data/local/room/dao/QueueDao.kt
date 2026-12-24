package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion

/**
 * DAO for the active Playback Queue (`queue_item`, blueprint §3 C-03). The whole replace/rebuild runs
 * inside a single Room transaction driven by `SessionRepositoryImpl` (Escenario 7): [clear] then
 * [insertAll], whose returned row ids let the caller point `PlaybackState` at the start position
 * (`[F-2]`). Reads come back ordered by `playbackPosition` — the effective order (`[F-3]`).
 */
@Suppress("TooManyFunctions") // Every write of the queue and the queries its transactions are made of.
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

    /**
     * Adds [trackId] as [insertion] says and rewrites both orders without gaps (`[F-8]`). [ids] is the enlarged queue
     * in its original order, `null` where there is no row; the ids no longer in the queue are ignored. Returns the new
     * id, or `null` when there are rows that [ids] does not list, because the queue was replaced.
     */
    @Transaction
    suspend fun enqueue(
        trackId: Long,
        insertion: QueueInsertion,
        ids: List<Long?>,
    ): Long? {
        val saved = getAllByPlaybackOrder().associateBy { it.id }
        if (!ids.toSet().containsAll(saved.keys)) {
            return null
        }
        val unplaced = QueueItem(trackId = trackId, originalPosition = Int.MAX_VALUE, playbackPosition = Int.MAX_VALUE)
        val newId = insertAll(listOf(unplaced)).single()
        val rows =
            ids.mapIndexed {
                    index,
                    id,
                ->
                if (index == insertion.index) unplaced.copy(id = newId) else id?.let(saved::get)
            }
        val playbackPositions =
            insertion.order.positions
                .mapNotNull { rows[it]?.id }
                .withIndex()
                .associate { (position, id) -> id to position }
        releaseAllPositions()
        updateAll(
            rows.filterNotNull().mapIndexed { position, row ->
                row.copy(originalPosition = position, playbackPosition = playbackPositions.getValue(row.id))
            },
        )
        return newId
    }

    /** Removes [id] and rewrites both orders without gaps (`[F-8]`). Returns whether it was in the queue. */
    @Transaction
    suspend fun remove(id: Long): Boolean {
        if (delete(id) == 0) {
            return false
        }
        val byPlayback = getAllByPlaybackOrder().mapIndexed { position, row -> row.copy(playbackPosition = position) }
        releaseAllPositions()
        updateAll(
            byPlayback
                .sortedBy { it.originalPosition }
                .mapIndexed { position, row -> row.copy(originalPosition = position) },
        )
        return true
    }

    /**
     * Rewrites both orders without gaps (`[F-8]`): [playbackIds] lists the queue as it plays and [originalIds] in its
     * original order. The ids no longer in the queue are ignored. Writes nothing when there are rows they do not list,
     * because the queue was replaced.
     */
    @Transaction
    suspend fun reorder(
        playbackIds: List<Long>,
        originalIds: List<Long>,
    ) {
        val saved = getAllByPlaybackOrder().associateBy { it.id }
        if (!playbackIds.toSet().containsAll(saved.keys)) {
            return
        }
        val playbackPositions =
            playbackIds.filter(saved::containsKey).withIndex().associate { (position, id) -> id to position }
        releaseAllPositions()
        updateAll(
            originalIds.mapNotNull(saved::get).mapIndexed { position, row ->
                row.copy(originalPosition = position, playbackPosition = playbackPositions.getValue(row.id))
            },
        )
    }

    @Query("SELECT * FROM queue_item WHERE id = :id")
    suspend fun findById(id: Long): QueueItem?

    @Query("DELETE FROM queue_item WHERE id = :id")
    suspend fun delete(id: Long): Int

    /** Moves every row to negative positions, which none keeps outside a transaction: both are unique. */
    @Query(
        "UPDATE queue_item SET originalPosition = -1 - originalPosition, playbackPosition = -1 - playbackPosition",
    )
    suspend fun releaseAllPositions()

    @Update
    suspend fun updateAll(items: List<QueueItem>)

    @Query("SELECT COUNT(*) FROM queue_item")
    suspend fun count(): Int
}
