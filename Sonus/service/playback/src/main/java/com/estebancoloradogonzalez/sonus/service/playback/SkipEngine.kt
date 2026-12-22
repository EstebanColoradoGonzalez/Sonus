package com.estebancoloradogonzalez.sonus.service.playback

/**
 * What [TrackSkipCoordinator] needs from the audio engine. Keeps the skip orchestration independent from
 * Media3 so it can be verified on the JVM (coding-standards §5.3). Main thread only.
 */
interface SkipEngine {
    val currentIndex: Int

    val currentPositionMs: Long

    val itemCount: Int

    /** Stops emitting sound without pausing, so the service keeps its foreground state. */
    fun silence()

    /** Undoes [silence]. */
    fun restoreSound()

    /** Moves to [index] and prepares it; whether it can be played is reported later as an engine event. */
    fun cue(index: Int)

    /** Moves to [index] at [positionMs] with sound on, playing or paused according to [play]. */
    fun start(
        index: Int,
        positionMs: Long,
        play: Boolean,
    )

    /** Stops playback with sound restored, leaving the engine at the start of [index]. */
    fun finish(index: Int)
}
