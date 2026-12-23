package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Where the engine was when the first skip of a burst arrived. [index] is the queue position in the
 * original order (see [QueueOrder]) and [positionMs] the exact playback cut. [isQueueEnded] is `true`
 * once the queue was exhausted, in which case [index] is its last playable track.
 * [canContinue] tells that a track was added after it ended, so moving forward goes on from there (US-020 RN-06).
 */
data class SkipOrigin(
    val index: Int,
    val positionMs: Long,
    val isQueueEnded: Boolean = false,
    val canContinue: Boolean = false,
)
