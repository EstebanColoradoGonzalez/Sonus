package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.isTrackEnd

/** A point within the track at queue position [index]. [durationMs] is `0` when unknown. */
data class PlaybackPoint(
    val index: Int,
    val positionMs: Long,
    val durationMs: Long,
) {
    /** The track is at its very end, which is never a listening point (US-016 RN-06). */
    val isAtEnd: Boolean
        get() = isTrackEnd(positionMs, durationMs)

    /** Same point as the Listener sees it: the engine holds a finished track slightly before its end. */
    fun asDisplayed(): PlaybackPoint = if (isAtEnd) copy(positionMs = durationMs) else this
}
