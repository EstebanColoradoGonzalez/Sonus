package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus

/** Whether there is a session, even stopped or ended: the repeat control is available (US-018 Scenario 14). */
internal fun PlaybackStatus.hasSession(): Boolean =
    when (this) {
        PlaybackStatus.PLAYING,
        PlaybackStatus.PREPARING,
        PlaybackStatus.PAUSED,
        PlaybackStatus.STOPPED,
        PlaybackStatus.QUEUE_ENDED,
        PlaybackStatus.ERROR,
        -> true
        PlaybackStatus.IDLE -> false
    }
