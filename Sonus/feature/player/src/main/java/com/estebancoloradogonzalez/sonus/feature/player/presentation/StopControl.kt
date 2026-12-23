package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus

/** Whether there is something to stop (US-017 Scenario 13). Without a session the control is hidden. */
internal fun PlaybackStatus.canStop(): Boolean =
    when (this) {
        PlaybackStatus.PLAYING,
        PlaybackStatus.PREPARING,
        PlaybackStatus.INTERRUPTED,
        PlaybackStatus.PAUSED,
        PlaybackStatus.ERROR,
        -> true
        PlaybackStatus.IDLE, PlaybackStatus.STOPPED, PlaybackStatus.QUEUE_ENDED -> false
    }
