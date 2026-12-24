package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Queue position that follows once the track at [index] reaches its end (US-018 Scenario 2), or `null` when the
 * queue ends. The ones at [unplayable], which are already known not to be playable, are passed over (US-029 RN-05).
 * Whether any other can be played is only known by preparing it (see [nextIndexAfterFailure]).
 */
fun nextIndexAfterEnd(
    index: Int,
    order: QueueOrder,
    repeatMode: RepeatMode,
    unplayable: Set<Int> = emptySet(),
): Int? =
    when (repeatMode) {
        RepeatMode.OFF -> order.after(index).firstOrNull { it !in unplayable }
        RepeatMode.ONE -> index
        RepeatMode.ALL -> (order.after(index) + order.positions).firstOrNull { it !in unplayable }
    }

/**
 * Queue position to try once the track at [index] fails (US-018 Scenario 7), or `null` when the queue ends.
 * [failed] holds every position that failed since a track last reached its end, including [index]. None is
 * retried: a queue that repeats and where everything fails ends after one lap (US-018 RN-05), and changing the
 * order meanwhile does not give them another chance (US-019 RN-08).
 */
fun nextIndexAfterFailure(
    index: Int,
    order: QueueOrder,
    repeatMode: RepeatMode,
    failed: Set<Int>,
): Int? {
    val candidates =
        when (repeatMode) {
            RepeatMode.OFF, RepeatMode.ONE -> order.after(index)
            RepeatMode.ALL -> order.after(index) + order.positions
        }
    return candidates.firstOrNull { it !in failed }
}
