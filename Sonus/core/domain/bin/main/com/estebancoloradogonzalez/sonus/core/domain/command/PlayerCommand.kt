package com.estebancoloradogonzalez.sonus.core.domain.command

import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/**
 * Transport intentions of the Listener over the Playback Engine (C1/C3, interfaces_contract §2.3).
 * `sealed` so the dispatch is exhaustive (`when` without `else`). Only the subtype required so far is
 * declared; the hierarchy grows story by story. Orders without parameters (stop, repeat, shuffle) go straight
 * through their use case.
 */
sealed interface PlayerCommand {
    /**
     * Build the Playback Queue from a [source] and start playing from [startTrackId] (`TRG-PLAY-01`).
     * [startTrackId] `null` means the first track of the context, or a random one with [startShuffled], which
     * also leaves shuffle on. Without it, the queue follows the mode that is already on (US-019).
     */
    data class PlayContext(
        val source: PlaybackSource,
        val startTrackId: TrackId?,
        val startShuffled: Boolean = false,
    ) : PlayerCommand

    /**
     * Toggles the engine between `PLAYING` and `PAUSED` over the current track (`TRG-PLAY-02`, §2.3).
     * No parameters — a pure switch that operates on the active session. A no-op when the engine has no
     * session (`IDLE`/`STOPPED`, Escenario 4). Pausing persists the exact cut (`resumeStatus=PAUSED`,
     * `positionMs`, plus `PlaybackProgress` for `PODCAST`, §5.1).
     */
    data object TogglePlayPause : PlayerCommand

    /**
     * Skips to the next playable track in the effective queue order (`TRG-PLAY-03`, §2.3). Past the last
     * one the queue ends; a no-op without a session or once the queue has ended.
     */
    data object Next : PlayerCommand

    /**
     * Restarts the current track when it is past the restart threshold; otherwise goes back to the
     * previous playable one (`TRG-PLAY-04`, §2.3). A no-op without a session.
     */
    data object Previous : PlayerCommand

    /**
     * Moves playback to [positionMs] within the current track (`TRG-PLAY-05`, §2.3), adjusted to its limits.
     * [playthroughId] is the [com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState.playthroughId]
     * the Listener was looking at: the order is dropped if the track changed or restarted meanwhile.
     */
    data class SeekTo(
        val positionMs: Long,
        val playthroughId: Long,
    ) : PlayerCommand

    /** Adds the track to the active queue at the place given by [mode] (`TRG-QUEUE-01`), without altering playback. */
    data class Enqueue(
        val trackId: TrackId,
        val mode: EnqueueMode,
    ) : PlayerCommand

    /**
     * Removes the place [queueItemId] from the active queue (`TRG-QUEUE-02`): the other copies of its track stay. If it
     * is the current one, the next playable track takes over.
     */
    data class RemoveFromQueue(
        val queueItemId: Long,
    ) : PlayerCommand

    /**
     * Moves the place [movedQueueItemId] within the active queue (`TRG-QUEUE-03`), without altering playback.
     * [orderedQueueItemIds] is the whole queue as it must play, which only differs from the current one in that place.
     */
    data class ReorderQueue(
        val orderedQueueItemIds: List<Long>,
        val movedQueueItemId: Long,
    ) : PlayerCommand
}
