package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Real-time projection of the Playback Engine for the presentation layer (mini-player and full player)
 * and, in parallel, the `MediaSession` (`TRG-OBS-01`, interfaces_contract §2.5). Immutable and observed
 * as a `StateFlow`. Not persisted: [status] is the runtime [PlaybackStatus].
 *
 * [durationMs] is `0` when unknown. [isSeekable] tells whether the file allows moving within it.
 * [playthroughId] identifies the current run of the track: it changes when the track changes or restarts,
 * not when seeking. [canContinueQueue] tells that the queue had ended and a track added later can follow, so "next"
 * has an effect in any repeat mode (US-020 RN-06). [currentQueueItemId] is the place of [currentTrack] in the queue, or
 * `null` when there is none or it is no longer in the library (US-021 RN-11). [isRestoring] tells that the saved
 * session is being read, so it is not known yet whether there is one (US-030 RN-09).
 */
data class NowPlayingState(
    val status: PlaybackStatus,
    val currentTrack: TrackView?,
    val positionMs: Long,
    val durationMs: Long,
    val repeatMode: RepeatMode,
    val shuffleEnabled: Boolean,
    val queueSize: Int,
    val isSeekable: Boolean,
    val playthroughId: Long,
    val canContinueQueue: Boolean = false,
    val currentQueueItemId: Long? = null,
    val isRestoring: Boolean = false,
) {
    /** The current track, or `null` when there is none, as when playback is stopped (US-031 Scenario 8). */
    val trackInPlayerId: TrackId?
        get() = currentTrack?.id?.takeIf { status != PlaybackStatus.STOPPED && status != PlaybackStatus.IDLE }

    companion object {
        /** Nominal boot projection: engine `IDLE`, empty queue, no track (§6.1). */
        val IDLE: NowPlayingState =
            NowPlayingState(
                status = PlaybackStatus.IDLE,
                currentTrack = null,
                positionMs = 0,
                durationMs = 0,
                repeatMode = RepeatMode.OFF,
                shuffleEnabled = false,
                queueSize = 0,
                isSeekable = false,
                playthroughId = 0,
            )
    }
}
