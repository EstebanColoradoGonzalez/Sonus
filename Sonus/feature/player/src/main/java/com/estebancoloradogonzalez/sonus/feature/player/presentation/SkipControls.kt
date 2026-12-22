package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus

/** Which skip controls the full player offers (US-015). */
internal data class SkipControls(
    val isPreviousEnabled: Boolean,
    val isNextEnabled: Boolean,
)

/** Skip controls for this status, or `null` when there is no session and they must be hidden. */
internal fun PlaybackStatus.toSkipControls(): SkipControls? =
    when (this) {
        PlaybackStatus.PLAYING,
        PlaybackStatus.PAUSED,
        PlaybackStatus.PREPARING,
        PlaybackStatus.STOPPED,
        PlaybackStatus.ERROR,
        -> SkipControls(isPreviousEnabled = true, isNextEnabled = true)
        PlaybackStatus.QUEUE_ENDED -> SkipControls(isPreviousEnabled = true, isNextEnabled = false)
        PlaybackStatus.IDLE -> null
    }
