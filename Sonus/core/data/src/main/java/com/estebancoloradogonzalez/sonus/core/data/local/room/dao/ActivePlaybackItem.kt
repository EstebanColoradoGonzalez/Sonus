package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/**
 * Projection of a persisted `QueueItem` joined with its `Track`, carrying what the Playback Engine
 * needs to build the media playlist and skip unplayable positions (`TRG-PLAY-01`, [RF-09]). Read in
 * `playbackPosition` order.
 */
data class ActivePlaybackItem(
    val queueItemId: Long,
    val trackId: Long,
    val uri: String,
    val availability: TrackAvailability,
)
