package com.estebancoloradogonzalez.sonus.core.domain.model

/** Outcome of seeking within the current track (see [resolveSeek]). */
sealed interface SeekResolution {
    /** Continue from [positionMs], playing or paused as it was. */
    data class Reposition(val positionMs: Long) : SeekResolution

    /** Paused at the very end: the track finishes once playback is resumed. */
    data object HoldAtEnd : SeekResolution

    /** The end was reached while playing, which equals the natural end of the track. */
    data object CompleteTrack : SeekResolution
}

/**
 * Resolves a seek to [targetMs] in a track of [durationMs] (US-016 RN-01/RN-03, repeat off). An order out
 * of range is adjusted to the closest edge. Seeking neither plays nor pauses, except that reaching the end
 * while playing finishes the track.
 */
fun resolveSeek(
    targetMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
): SeekResolution {
    val positionMs = targetMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
    return when {
        !isTrackEnd(positionMs, durationMs) -> SeekResolution.Reposition(positionMs)
        isPlaying -> SeekResolution.CompleteTrack
        else -> SeekResolution.HoldAtEnd
    }
}

/**
 * Last position the engine can hold without finishing a track of [durationMs]: one millisecond before the
 * end, which for the Listener is the end itself.
 */
fun lastHoldablePositionMs(durationMs: Long): Long = (durationMs - 1).coerceAtLeast(0L)

/** Whether [positionMs] is the end of a track, which is never a listening point (US-016 RN-06). */
fun isTrackEnd(
    positionMs: Long,
    durationMs: Long,
): Boolean = durationMs > 0 && positionMs >= lastHoldablePositionMs(durationMs)
