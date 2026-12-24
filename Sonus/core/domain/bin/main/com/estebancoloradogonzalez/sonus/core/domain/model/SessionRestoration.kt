package com.estebancoloradogonzalez.sonus.core.domain.model

/** What the durations of a track in the library and in the player may differ, since each one measures the file. */
private const val DURATION_TOLERANCE_MS = 100L

/**
 * Where a saved session is taken up again: at [positionMs] of the track at queue position [index], which lasts
 * [durationMs], or `0` when it is only known once its file is prepared. [isAsSaved] tells that nothing changed.
 */
data class SessionRestoration(
    val index: Int,
    val positionMs: Long,
    val durationMs: Long,
    val isAsSaved: Boolean,
)

/**
 * Resolves where this session is taken up again, or `null` when none of its tracks can be played (US-030 RN-06). When
 * the current one is not available, the next one in the order it plays takes over, or else the first one of the queue,
 * whatever the repeat mode. It starts at its listening point, if it has one.
 *
 * The file of a stopped session is not opened until it is resumed, so its position is checked here with the duration
 * of the library (RN-08). See [restorablePositionMs] for a paused one.
 */
fun SavedSession.toRestoration(): SessionRestoration? {
    val current = tracks.indexOfFirst { it.queueItemId == currentQueueItemId }
    val following = if (current >= 0) listOf(current) + order.after(current) else emptyList()
    val index =
        (following + order.positions).firstOrNull { tracks[it].availability == TrackAvailability.AVAILABLE }
            ?: return null
    val track = tracks[index]
    val startMs = if (index == current) positionMs else track.listeningPointMs
    return when (resumeStatus) {
        ResumeStatus.PAUSED -> SessionRestoration(index, startMs, durationMs = 0L, isAsSaved = index == current)
        ResumeStatus.STOPPED -> {
            val point = track.stoppedPoint(startMs)
            point.copy(index = index, isAsSaved = index == current && point.positionMs == positionMs)
        }
    }
}

/** Stopped at its very end, the position is the duration: resuming finishes the track (US-024 RN-05). */
private fun SavedQueueTrack.stoppedPoint(startMs: Long): SessionRestoration {
    val excessMs = startMs - durationMs
    val isKnown = durationMs > 0
    return when {
        isKnown && excessMs > DURATION_TOLERANCE_MS -> SessionRestoration(0, 0L, durationMs, isAsSaved = false)
        isKnown && excessMs >= -DURATION_TOLERANCE_MS -> SessionRestoration(0, startMs, startMs, isAsSaved = false)
        else -> SessionRestoration(0, startMs, durationMs, isAsSaved = false)
    }
}

/**
 * Where a paused track is left once its file is prepared (US-030 RN-08): at [positionMs], unless it is past
 * [durationMs], because the file changed, or the file does not allow moving within it.
 */
fun restorablePositionMs(
    positionMs: Long,
    durationMs: Long,
    isSeekable: Boolean,
): Long {
    val isPastEnd = durationMs in 1 until positionMs
    return if (isSeekable && !isPastEnd) positionMs else 0L
}
