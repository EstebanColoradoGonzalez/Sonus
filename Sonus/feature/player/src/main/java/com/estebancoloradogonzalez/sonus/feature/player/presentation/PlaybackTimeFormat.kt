package com.estebancoloradogonzalez.sonus.feature.player.presentation

private const val MS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
private const val TWO_DIGITS = 2
internal const val MS_PER_HOUR = MS_PER_SECOND * SECONDS_PER_MINUTE * MINUTES_PER_HOUR

/** Writes [timeMs] as `m:ss`, or as `h:mm:ss` when [withHours] (US-016, UI detail). */
internal fun formatPlaybackTime(
    timeMs: Long,
    withHours: Boolean,
): String {
    val totalSeconds = timeMs / MS_PER_SECOND
    val totalMinutes = totalSeconds / SECONDS_PER_MINUTE
    val seconds = (totalSeconds % SECONDS_PER_MINUTE).twoDigits()
    return if (withHours) {
        "${totalMinutes / MINUTES_PER_HOUR}:${(totalMinutes % MINUTES_PER_HOUR).twoDigits()}:$seconds"
    } else {
        "$totalMinutes:$seconds"
    }
}

private fun Long.twoDigits(): String = toString().padStart(TWO_DIGITS, '0')
