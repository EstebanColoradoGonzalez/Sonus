package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Which skip controls are offered (US-015), alike in the full player, the mini-player and the controls of the system
 * (US-026 RN-03).
 */
data class SkipControls(
    val isPreviousEnabled: Boolean,
    val isNextEnabled: Boolean,
)

/**
 * Skip controls for this status, or `null` when there is no session and they must be hidden. An ended queue only
 * goes on forward when all of it repeats (US-018 Scenario 9) or when it [canContinue] with a track added later
 * (US-020 Scenario 8).
 */
fun PlaybackStatus.toSkipControls(
    repeatMode: RepeatMode,
    canContinue: Boolean,
): SkipControls? =
    when (this) {
        PlaybackStatus.PLAYING,
        PlaybackStatus.INTERRUPTED,
        PlaybackStatus.PAUSED,
        PlaybackStatus.PREPARING,
        PlaybackStatus.STOPPED,
        PlaybackStatus.ERROR,
        -> SkipControls(isPreviousEnabled = true, isNextEnabled = true)
        PlaybackStatus.QUEUE_ENDED ->
            SkipControls(isPreviousEnabled = true, isNextEnabled = canContinue || repeatMode == RepeatMode.ALL)
        PlaybackStatus.IDLE -> null
    }
