package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Runtime state of the Playback Engine (domain_and_state_model §4/§5.1). Lives in memory
 * (Service/ViewModel) and is **never persisted** — only its resumable subset ([ResumeStatus]) plus
 * `positionMs` and the queue pointer survive a restart ([RNF-05]).
 *
 * - [IDLE]: no track loaded (nominal boot state).
 * - [PREPARING]: decoding/initializing the stream before sound is emitted ([RNF-02]).
 * - [PLAYING]: emitting the audio stream to the hardware.
 * - [INTERRUPTED]: silenced by another app, which is expected to finish; goes on by itself if it is short (US-027).
 * - [PAUSED]: paused by the Listener, focus loss, or peripheral disconnect.
 * - [STOPPED]: explicitly stopped by the Listener; session closed, but it can be resumed (US-017).
 * - [QUEUE_ENDED]: no track is left to play; the session stays at the start of the last one (US-015).
 * - [ERROR]: unrecoverable failure of the current track; triggers auto-skip ([RF-09]).
 */
enum class PlaybackStatus {
    IDLE,
    PREPARING,
    PLAYING,
    INTERRUPTED,
    PAUSED,
    STOPPED,
    QUEUE_ENDED,
    ERROR,
}
