package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One position of the Playback Queue as the domain builds it, before persistence assigns the
 * `QueueItem.id` (domain_and_state_model §2, `[F-3]`). Carries the **double order**: [originalPosition]
 * is the stable sequential order and [playbackPosition] is the effective one. They are always
 * built equal: with shuffle on, the engine permutes [playbackPosition] when it loads the queue, because it
 * holds the most recent mode (US-019). Both are contiguous from 0 without gaps (`[F-8]`).
 */
data class QueueEntry(
    val trackId: TrackId,
    val originalPosition: Int,
    val playbackPosition: Int,
)
