package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Queue repeat mode ([RF-08], domain_and_state_model §4). Persisted by stable name in
 * `PlaybackState`. New sessions start at [OFF] (§6.1).
 *
 * - [OFF]: playback stops when the queue is exhausted.
 * - [ONE]: repeats the current track indefinitely.
 * - [ALL]: restarts from the beginning when the queue is exhausted.
 */
enum class RepeatMode {
    OFF,
    ONE,
    ALL,
}

/** Mode that follows when the Listener taps the repeat control: off, whole queue, one track (US-018 Scenario 1). */
fun RepeatMode.next(): RepeatMode =
    when (this) {
        RepeatMode.OFF -> RepeatMode.ALL
        RepeatMode.ALL -> RepeatMode.ONE
        RepeatMode.ONE -> RepeatMode.OFF
    }
