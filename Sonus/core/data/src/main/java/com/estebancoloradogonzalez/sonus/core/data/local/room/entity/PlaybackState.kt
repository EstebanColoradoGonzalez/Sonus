package com.estebancoloradogonzalez.sonus.core.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus

/**
 * Snapshot of the active session (domain_and_state_model §2/§5.1, [RF-14]/[RNF-05]). A **singleton**:
 * a single row `id = 1`, seeded in the Big Bang (§6.1) with an empty queue in the nominal boot state.
 * [currentQueueItemId] is the authoritative pointer to a `QueueItem` **position** (not a `trackId`,
 * `[F-2]`), `null` when the queue is empty. Only the resumable subset is persisted ([resumeStatus]):
 * transient states are never stored, so restore never autoplays ([RNF-05]). Enums serialized by stable
 * name via `RoomTypeConverters`.
 */
@Entity(tableName = "playback_state")
data class PlaybackState(
    @PrimaryKey val id: Int = 1,
    val currentQueueItemId: Long?,
    val positionMs: Long,
    val repeatMode: RepeatMode,
    val shuffleEnabled: Boolean,
    val resumeStatus: ResumeStatus,
)
