package com.estebancoloradogonzalez.sonus.core.data.local.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One position of the active Playback Queue (domain_and_state_model §2, [RF-14]/[RNF-05]). Persisted
 * so the session survives an OOM kill. Holds the **double order** (`[F-3]`): [originalPosition] is the
 * stable sequential order and [playbackPosition] is the effective one — both unique and contiguous
 * (`[F-8]`). [id] is the pointer target referenced by `PlaybackState.currentQueueItemId` (`[F-2]`), so
 * the same [trackId] may repeat across positions. `CASCADE` on [trackId]: a purged track leaves the
 * queue (Invariant 2 / [RF-09]).
 */
@Entity(
    tableName = "queue_item",
    indices = [
        Index(value = ["trackId"]),
        Index(value = ["originalPosition"], unique = true),
        Index(value = ["playbackPosition"], unique = true),
    ],
    foreignKeys = [
        ForeignKey(
            entity = Track::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class QueueItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val originalPosition: Int,
    val playbackPosition: Int,
)
