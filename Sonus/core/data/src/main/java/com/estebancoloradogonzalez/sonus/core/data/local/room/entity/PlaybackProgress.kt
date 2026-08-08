package com.estebancoloradogonzalez.sonus.core.data.local.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Resume marker for a single track (domain_and_state_model §2, `[F-11]`). Populated **only** for
 * `PODCAST` tracks so the Listener can retake a long sequential listen from where it stopped. Not a
 * behavioral datum ([RNF-07]): a single operative position per track, like a reading bookmark — no
 * play counts, no habits. `CASCADE` on [trackId]: a purged track forgets its marker.
 */
@Entity(
    tableName = "playback_progress",
    foreignKeys = [
        ForeignKey(
            entity = Track::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaybackProgress(
    @PrimaryKey val trackId: Long,
    val positionMs: Long,
)
