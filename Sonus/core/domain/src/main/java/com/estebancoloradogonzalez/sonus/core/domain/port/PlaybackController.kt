package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Port toward the Playback Engine (C-02) — the domain's only handle on transport (blueprint §3,
 * [RF-07]/[RF-13]). Implemented in `:app`/`:service:playback` over Media3 (ADR-002). Only the
 * operations required so far are declared.
 */
@Suppress("TooManyFunctions") // One function per order of the Listener; the set grows story by story.
interface PlaybackController {
    /**
     * Prepares and starts playback of the current session (the queue and pointer already persisted by
     * [SessionRepository]). Transition `IDLE/STOPPED → PREPARING → PLAYING`, sub-second ([RNF-02],
     * §5.1). When the current track is `PODCAST` with a resume marker, playback starts from the
     * persisted `positionMs` (Escenario 6); tracks that turn out non-`AVAILABLE` are auto-skipped
     * ([RF-09], Scenario 10). With shuffle on, the current track goes first and the rest follow in a random
     * order (US-019); [startShuffled] turns it on.
     */
    suspend fun prepareAndPlay(startShuffled: Boolean)

    /**
     * Takes up the saved session again, paused or stopped as it was, without playing it or claiming the audio
     * (`TRG-ENV-05`, US-030). Changes nothing when one is loaded. What is requested meanwhile prevails: another queue
     * replaces it, and a track added goes to it. Fails with `NoActiveSession` when nothing can be restored.
     */
    suspend fun restoreSession(): OperationResult<Unit>

    /**
     * Saves the listening point of the `PODCAST` that is playing or paused, because its queue is about to be replaced
     * (US-024 RN-03), with the same rules as leaving it with [skipToNext]. Returns once it, and everything requested
     * before, is saved. Playback goes on untouched. Without a session it saves nothing, and gives up the one that is
     * being restored (US-030 RN-10).
     */
    suspend fun saveListeningPoint()

    /**
     * Toggles the engine between `PLAYING` and `PAUSED` over the current track (`TRG-PLAY-02`, §5.1).
     * A pure switch: pausing stops emission immediately and persists the exact cut
     * (`resumeStatus=PAUSED`, `positionMs`, plus `PlaybackProgress` for `PODCAST`); resuming restarts
     * from the persisted `positionMs` sub-second ([RNF-02]). A stopped session is resumed too (US-017
     * RN-04). A safe no-op without a session or once the queue has ended. Reflected in real time on every
     * surface (C1/C3) through [observeNowPlaying].
     */
    suspend fun togglePlayPause()

    /**
     * Skips to the next playable track (`TRG-PLAY-03`, §5.1). Always ends up playing, even from a pause,
     * except past the last track, which ends the queue. Rapid taps are applied in order and only the final
     * track sounds (contract §4.1). A safe no-op when there is no session.
     */
    suspend fun skipToNext()

    /**
     * Restarts the current track or goes back to the previous playable one, depending on the live position
     * (`TRG-PLAY-04`, §5.1). Same burst and no-session behavior as [skipToNext].
     */
    suspend fun skipToPrevious()

    /**
     * Moves playback to [positionMs] within the current track (`TRG-PLAY-05`, §5.1) without playing or
     * pausing; reaching the end while playing finishes the track. The new position is persisted right away,
     * also as the listening point of a `PODCAST`. A safe no-op when the track does not admit seeking or
     * [playthroughId] is no longer the current one.
     */
    suspend fun seekTo(
        positionMs: Long,
        playthroughId: Long,
    )

    /**
     * Stops playback and closes the session (`TRG-PLAY-06`, §5.1), keeping its track, position and queue so
     * it can be resumed. Releases the audio and withdraws the system controls. Prevails over a track being
     * prepared and over pending skips. A safe no-op when there is nothing to stop.
     */
    suspend fun stop()

    /**
     * Advances the repeat mode: off, whole queue, one track (`TRG-PLAY-07`, US-018). Resolved from the live
     * mode, so no tap of a rapid series is lost. Only decides what happens later: it never plays, pauses or
     * moves. The mode is persisted and outlives the queue. A safe no-op when there is no session.
     */
    suspend fun cycleRepeatMode()

    /**
     * Turns shuffle on or off (`TRG-PLAY-08`, US-019). Resolved from the live mode, so no tap of a rapid series is
     * lost. On, the current track goes first and the rest follow in a new random order; off, the queue recovers
     * its original one. It never plays, pauses or moves. The mode is persisted with the order and outlives the
     * queue. A safe no-op when there is no session.
     */
    suspend fun toggleShuffle()

    /**
     * Adds [trackId] to the active queue (`TRG-QUEUE-01`, US-020), right after the current track or at the end. It
     * never plays, pauses or moves. Orders apply in the order they arrive, also after [prepareAndPlay]. Fails with
     * `NoActiveSession` when no queue is loaded, once any restoration in progress is over, or `EntityNotFound` when the
     * track is gone.
     */
    suspend fun enqueue(
        trackId: TrackId,
        mode: EnqueueMode,
    ): OperationResult<Unit>

    /**
     * Removes the place [queueItemId] from the active queue (`TRG-QUEUE-02`, US-021). Playback goes on untouched unless
     * it is the current track: then the next playable one takes over, playing, paused or stopped like it was, or the
     * queue ends. Without tracks left the session is closed. Fails, changing nothing, with `NoActiveSession` when no
     * queue is loaded or `EntityNotFound` when the place is no longer in it.
     */
    suspend fun removeFromQueue(queueItemId: Long): OperationResult<Unit>

    /**
     * Moves the place [movedQueueItemId] so that the active queue plays in the order of [orderedQueueItemIds]
     * (`TRG-QUEUE-03`, US-022). It never plays, pauses or changes the current track. With shuffle off the original
     * order changes too. Fails, changing nothing, with `NoActiveSession` when no queue is loaded or `ReorderMismatch`
     * when the queue is no longer the one that was reordered.
     */
    suspend fun reorderQueue(
        orderedQueueItemIds: List<Long>,
        movedQueueItemId: Long,
    ): OperationResult<Unit>

    /** Real-time engine projection (`TRG-OBS-01`, §2.5). */
    fun observeNowPlaying(): Flow<NowPlayingState>

    /**
     * Emits once each time the system does not let an order of the screens sound, because another app has the audio
     * (US-027 RN-07). A rapid series of skips counts as one order. Nothing is kept for whoever observes it later.
     */
    fun observeRejectedOrders(): Flow<Unit>

    /**
     * Emits once the tracks that failed in a row have been passed over (US-029 RN-06): when another one sounds or is
     * left ready, or when the queue ends. Nothing is kept for whoever observes it later.
     */
    fun observeSkipNotices(): Flow<SkipNotice>
}
