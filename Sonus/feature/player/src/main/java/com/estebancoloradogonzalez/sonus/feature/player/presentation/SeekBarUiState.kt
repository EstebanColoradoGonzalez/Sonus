package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus

/** What the progress bar shows (US-016). [durationMs] is `0` when unknown. */
data class SeekBarUiState(
    val positionMs: Long,
    val durationMs: Long,
    val isEnabled: Boolean,
) {
    private val usesHours = maxOf(positionMs, durationMs) >= MS_PER_HOUR

    /** Place of the thumb, from 0 to 1; it stays at the start when the duration is unknown. */
    val fraction: Float =
        if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    val elapsedTime: String = formatPlaybackTime(positionMs, usesHours)

    /** `null` when the duration is unknown. */
    val totalTime: String? = if (durationMs > 0) formatPlaybackTime(durationMs, usesHours) else null
}

/**
 * Bar for this state (US-016 Scenario 11), or `null` when there is no session and it must be hidden.
 * While the Listener seeks, [targetMs] takes the place of the live position.
 */
internal fun NowPlayingState.toSeekBarUiState(targetMs: Long? = null): SeekBarUiState? =
    when (status) {
        PlaybackStatus.IDLE -> null
        PlaybackStatus.PREPARING, PlaybackStatus.STOPPED -> SeekBarUiState(positionMs, durationMs, isEnabled = false)
        PlaybackStatus.PLAYING, PlaybackStatus.INTERRUPTED, PlaybackStatus.PAUSED ->
            SeekBarUiState(targetMs ?: positionMs, durationMs, isEnabled = isSeekable && durationMs > 0)
        PlaybackStatus.ERROR, PlaybackStatus.QUEUE_ENDED ->
            SeekBarUiState(positionMs = 0, durationMs = durationMs, isEnabled = false)
    }
