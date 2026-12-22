package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Outcome of a `TogglePlayPause` (`TRG-PLAY-02`, §5.1) resolved from the live engine state. Pure
 * transport policy over the [PlaybackStatus] state machine, so the branch (including the safe no-op)
 * is decided here and unit-tested, and the engine only applies it.
 *
 * - [PLAY]: resume the paused session (`PAUSED → PLAYING`).
 * - [PAUSE]: pause the active session and persist the cut (`PLAYING/PREPARING → PAUSED`).
 * - [NONE]: no session to toggle — a safe no-op (`IDLE`/`STOPPED`/`ERROR`, Escenario 4).
 */
enum class ToggleAction {
    PLAY,
    PAUSE,
    NONE,
}

/**
 * Resolves the [ToggleAction] for the current [PlaybackStatus]. `PREPARING` counts as a play intent
 * (so toggling pauses it); the transient/terminal states without a resumable session are a no-op.
 */
fun PlaybackStatus.toToggleAction(): ToggleAction =
    when (this) {
        PlaybackStatus.PLAYING, PlaybackStatus.PREPARING -> ToggleAction.PAUSE
        PlaybackStatus.PAUSED -> ToggleAction.PLAY
        PlaybackStatus.IDLE, PlaybackStatus.STOPPED, PlaybackStatus.ERROR -> ToggleAction.NONE
    }
