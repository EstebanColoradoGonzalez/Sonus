package com.estebancoloradogonzalez.sonus.service.playback

/** Decides when the notification may follow the engine (US-025 RN-02). Main thread only. */
class NotificationPolicy(
    private val skips: TrackSkipCoordinator,
) {
    /**
     * Whether the notification must be brought up to date; otherwise it stays as it is, shown or not:
     *
     * - The engine is idle for a moment between two tracks checked in silence. Withdrawing it would take the service
     *   out of the foreground, and the system may not let it come back from the background.
     * - The session was stopped and is being resumed: nothing is shown until a track is about to play (US-017 RN-02).
     * - No track of the queue has proved to be playable yet.
     */
    fun allowsUpdate(isEngineIdle: Boolean): Boolean =
        if (isEngineIdle) {
            !skips.isNavigating
        } else {
            !skips.closure.areControlsWithdrawn && skips.progress.hasPlayed
        }
}
