package com.estebancoloradogonzalez.sonus.service.playback

/** The owners of each kind of order over the active session, shared by the surfaces that relay them. */
data class PlaybackCoordinators(
    val skips: TrackSkipCoordinator,
    val seeks: TrackSeekCoordinator,
    val repeats: TrackRepeatCoordinator,
    val shuffles: TrackShuffleCoordinator,
    val enqueues: TrackEnqueueCoordinator,
    val removals: TrackRemovalCoordinator,
    val reorders: TrackReorderCoordinator,
    val points: ListeningPointCoordinator,
    val interruptions: InterruptionCoordinator,
    val outputLosses: OutputLossCoordinator,
    val restores: SessionRestoreCoordinator,
)
