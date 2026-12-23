package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipControls
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.core.domain.model.toSkipControls
import com.estebancoloradogonzalez.sonus.core.domain.model.toToggleAction

/**
 * What the notification, the lockscreen, the headset and other apps can do now (US-026 RN-03). [skips] is `null`
 * without a session, when the modes are not offered either. [isTrackActive] tells that a track sounds, is paused,
 * interrupted or being prepared, and [isAdvancing] that it sounds.
 */
data class TransportControls(
    val toggle: ToggleAction,
    val skips: SkipControls?,
    val canSeek: Boolean,
    val isTrackActive: Boolean,
    val isAdvancing: Boolean,
)

/** Controls for this status, with the same rules as the full player. [isSeekable] refers to the current track. */
internal fun PlaybackStatus.toTransportControls(
    repeatMode: RepeatMode,
    canContinue: Boolean,
    isSeekable: Boolean,
): TransportControls {
    val isLoaded =
        when (this) {
            PlaybackStatus.PLAYING, PlaybackStatus.INTERRUPTED, PlaybackStatus.PAUSED -> true
            PlaybackStatus.PREPARING,
            PlaybackStatus.STOPPED,
            PlaybackStatus.QUEUE_ENDED,
            PlaybackStatus.ERROR,
            PlaybackStatus.IDLE,
            -> false
        }
    return TransportControls(
        toggle = toToggleAction(),
        skips = toSkipControls(repeatMode, canContinue),
        canSeek = isLoaded && isSeekable,
        isTrackActive = isLoaded || this == PlaybackStatus.PREPARING,
        isAdvancing = this == PlaybackStatus.PLAYING,
    )
}
