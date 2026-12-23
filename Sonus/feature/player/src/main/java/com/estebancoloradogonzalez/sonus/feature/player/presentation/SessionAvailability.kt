package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus

/** Whether there is a session, even stopped or ended: the repeat (US-018 Scenario 14) and shuffle
 * (US-019 Scenario 13) controls and the queue (US-021 Scenario 12) are available. */
internal fun PlaybackStatus.hasSession(): Boolean =
    when (this) {
        PlaybackStatus.PLAYING,
        PlaybackStatus.PREPARING,
        PlaybackStatus.INTERRUPTED,
        PlaybackStatus.PAUSED,
        PlaybackStatus.STOPPED,
        PlaybackStatus.QUEUE_ENDED,
        PlaybackStatus.ERROR,
        -> true
        PlaybackStatus.IDLE -> false
    }
