package com.estebancoloradogonzalez.sonus.service.playback

/**
 * Decides what follows when the audio output in use is lost, like when the headphones are unplugged (US-028, [RF-11]).
 * The engine has already paused by itself; this lets the audio go and saves the session. Nothing sounds again until the
 * Listener asks for it. Confined to the main thread, like the engine.
 */
class OutputLossCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val interruptions: InterruptionCoordinator,
) {
    /** How many times an output was lost. An order in progress compares it to know if it may still sound (RN-05). */
    var lossCount = 0
        private set

    /** The output was lost; [wasPlayRequested] tells whether a track sounded, was about to or waited until then. */
    fun onOutputLost(wasPlayRequested: Boolean) {
        lossCount++
        // Also when nothing sounded: otherwise the engine would not report the next loss (RN-05).
        engine.releaseAudio()
        when {
            // The burst saves its destination once it is known.
            skips.isNavigating -> skips.onPlayRequestChanged(isRequested = false)
            wasPlayRequested -> interruptions.onInterrupted()
        }
    }
}
