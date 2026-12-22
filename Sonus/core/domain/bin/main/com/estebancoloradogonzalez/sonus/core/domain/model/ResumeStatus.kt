package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Resumable subset of [PlaybackStatus] that is persisted in `PlaybackState` (`[F-10]`,
 * domain_and_state_model §4). Transient states (`PLAYING`/`PREPARING`/`ERROR`) are never persisted:
 * on restore after an OOM kill there must be no autoplay ([RNF-05]).
 *
 * - [STOPPED]: session closed by the Listener.
 * - [PAUSED]: open session, paused; restored ready to resume from `positionMs`.
 */
enum class ResumeStatus {
    STOPPED,
    PAUSED,
}
