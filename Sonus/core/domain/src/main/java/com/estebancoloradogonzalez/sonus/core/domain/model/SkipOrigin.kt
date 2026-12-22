package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Where the engine was when the first skip of a burst arrived. [index] is the position in the effective
 * queue order (`playbackPosition`) and [positionMs] the exact playback cut. [isQueueEnded] is `true`
 * once the queue was exhausted, in which case [index] is its last playable track.
 */
data class SkipOrigin(
    val index: Int,
    val positionMs: Long,
    val isQueueEnded: Boolean = false,
)
