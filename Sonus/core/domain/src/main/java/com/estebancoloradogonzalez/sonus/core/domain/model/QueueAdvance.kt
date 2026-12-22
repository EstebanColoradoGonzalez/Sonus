package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Queue position that follows once the track at [index] reaches its end (US-018 Scenario 2), or `null` when the
 * queue ends. Whether that track can be played is only known by preparing it (see [nextIndexAfterFailure]).
 */
fun nextIndexAfterEnd(
    index: Int,
    queueSize: Int,
    repeatMode: RepeatMode,
): Int? =
    when (repeatMode) {
        RepeatMode.OFF -> following(index, queueSize)
        RepeatMode.ONE -> index
        RepeatMode.ALL -> (index + 1) % queueSize
    }

/**
 * Queue position to try once the track at [index] fails (US-018 Scenario 7), or `null` when the queue ends.
 * [failed] holds every position that failed since a track last reached its end, including [index]: repeating the
 * whole queue never retries them, so a queue where everything fails ends after one lap (RN-05).
 */
fun nextIndexAfterFailure(
    index: Int,
    queueSize: Int,
    repeatMode: RepeatMode,
    failed: Set<Int>,
): Int? =
    when (repeatMode) {
        RepeatMode.OFF, RepeatMode.ONE -> following(index, queueSize)
        RepeatMode.ALL -> ((index + 1 until queueSize) + (0..index)).firstOrNull { it !in failed }
    }

private fun following(
    index: Int,
    queueSize: Int,
): Int? = (index + 1).takeIf { it < queueSize }
