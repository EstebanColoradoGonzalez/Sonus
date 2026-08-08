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
