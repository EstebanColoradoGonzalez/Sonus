package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.core.domain.model.next
import com.estebancoloradogonzalez.sonus.core.domain.model.toToggleAction
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/**
 * Facade over the Media3 [Player] (ADR-002) that hosts the runtime side of the Playback Engine
 * (blueprint §3 C-02, [RF-07]). Operates on the [PersistingPlayer] wrapper, so pausing, skipping, seeking,
 * stopping, repeating or shuffling from here behaves exactly like a C3 media button does. Hydrates the persisted
 * session into the player playlist, publishes the state through [NowPlayingPublisher] as the engine
 * transitions, and reports ready, failed and finished tracks to [TrackSkipCoordinator], which enforces
 * **continuity over correctness** (Invariant 6 / [RF-09]). Constructed by [PlaybackService] on the main
 * thread so the player is created with a valid `Looper`.
 */
@Suppress("TooManyFunctions") // One function per order of the Listener; the set grows story by story.
class SonusPlayer(
    val player: Player,
    private val loadedQueue: LoadedQueue,
    private val playbackStateDao: PlaybackStateDao,
    private val publisher: NowPlayingPublisher,
    private val coordinators: PlaybackCoordinators,
    private val rejectedOrderBus: RejectedOrderBus,
) {
    private val skips = coordinators.skips
    private val seeks = coordinators.seeks
    private val points = coordinators.points
    private val interruptions = coordinators.interruptions
    private val outputLosses = coordinators.outputLosses

    init {
        player.addListener(EngineListener())
        publisher.observeQueue()
        publisher.followCurrentTrack()
        points.followSaved()
        skips.followAvailability()
    }

    /**
     * Loads the persisted queue (in its original order) into the player, positioned at
     * `PlaybackState.currentQueueItemId` and `positionMs`, and starts playback sub-second ([RNF-02],
     * §5.1). A `PODCAST` start resumes from its persisted `positionMs` (Scenario 6). The saved repeat mode
     * is applied too, off for new content (US-041 RN-09), and shuffle, which [startShuffled] turns on
     * (US-019). When the system does not let it sound, it is left paused there (US-027 Scenario 8), and also when the
     * audio output is lost while the queue is being read (US-028 Scenario 4).
     */
    suspend fun prepareAndPlayCurrentSession(startShuffled: Boolean) {
        val lossCount = outputLosses.lossCount
        coordinators.enqueues.whileLoading {
            val queue = loadedQueue.persisted()
            if (queue.isEmpty()) {
                return@whileLoading
            }
            val state = playbackStateDao.get()
            val startIndex = queue.indexOfFirst { it.queueItemId == state?.currentQueueItemId }.coerceAtLeast(0)
            val startPositionMs = state?.positionMs ?: 0L
            val items = queue.map { MediaItem.fromUri(it.uri) }
            val isShuffled =
                coordinators.shuffles.isEnabledForNewQueue(startShuffled, state?.shuffleEnabled ?: false)
            interruptions.yieldToOrder()
            loadedQueue.onLoaded(queue)
            skips.onSessionLoaded(startIndex, state?.repeatMode ?: RepeatMode.OFF, startPositionMs)
            player.setMediaItems(items, startIndex, startPositionMs)
            coordinators.shuffles.onQueueLoaded(startIndex, isShuffled)
            player.prepare()
            val isOutputKept = outputLosses.lossCount == lossCount
            if (isOutputKept) {
                player.playWhenReady = true
            }
            if (!player.playWhenReady) {
                interruptions.savePaused(startIndex, startPositionMs)
                if (isOutputKept) {
                    reportRejection()
                }
            }
        }
    }

    /**
     * Toggles the engine between `PLAYING` and `PAUSED` over the current session (`TRG-PLAY-02`,
     * §5.1). The branch is resolved by the pure [toToggleAction] policy from the live status:
     * pausing persists the cut through [PersistingPlayer.pause]; resuming just plays, also a stopped
     * session (US-017 RN-04); with no session to resume it is a safe no-op (Scenario 4). Idempotent over
     * the live state, so bursts converge to the final state without queueing intermediate transitions
     * (coalescence, contract §4.1).
     */
    fun togglePlayPause() {
        when (publisher.status.toToggleAction()) {
            ToggleAction.PAUSE -> player.pause()
            ToggleAction.PLAY -> playFromScreen()
            ToggleAction.NONE -> Unit
        }
        if (skips.isNavigating) {
            // The engine may have nothing to tell: only what happens once it settles has changed.
            publisher.publish()
        }
    }

    /** Takes up the saved session again (`TRG-ENV-05`), without playing it, and publishes it. */
    suspend fun restoreSession(): OperationResult<Unit> =
        coordinators.restores.restore(isWanted = { publisher.isRestorationAwaited }).also { result ->
            when (result) {
                is OperationResult.Success -> if (player.mediaItemCount > 0) publisher.publish()
                is OperationResult.Failure -> Unit
            }
        }

    private fun playFromScreen() {
        player.play()
        // A stopped session looks for its track first, and is told later whether it may sound.
        skips.onScreenOrder()
        if (!skips.isNavigating && skips.closure.isOpen && !player.playWhenReady) {
            reportRejection()
        }
    }

    /** If the track being prepared fails later, only the rejection explains why nothing sounds (US-029 RN-08). */
    private fun reportRejection() {
        if (player.playbackState == Player.STATE_BUFFERING) {
            skips.failures.onOrderRejected()
        }
        rejectedOrderBus.report()
    }

    /** Skips forward (`TRG-PLAY-03`) through the path shared by every surface. */
    fun skipToNext() {
        player.seekToNext()
        skips.onScreenOrder()
    }

    /** Restarts or skips back (`TRG-PLAY-04`) through the path shared by every surface. */
    fun skipToPrevious() {
        player.seekToPrevious()
        skips.onScreenOrder()
    }

    /** Seeks within the current track (`TRG-PLAY-05`), as long as [playthroughId] is still the current one. */
    fun seekTo(
        positionMs: Long,
        playthroughId: Long,
    ) = seeks.seek(positionMs, playthroughId)

    /** Stops and closes the session (`TRG-PLAY-06`) through the path shared by every surface. */
    fun stop() = player.stop()

    /** Advances the live repeat mode (`TRG-PLAY-07`) through the path shared by every surface. */
    fun cycleRepeatMode() {
        player.repeatMode = player.repeatMode.toRepeatMode().next().toMedia3RepeatMode()
    }

    /** Turns shuffle on or off from the live mode (`TRG-PLAY-08`) through the path shared by every surface. */
    fun toggleShuffle() {
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    /** Adds a track to the queue (`TRG-QUEUE-01`) and publishes what it changes, once saved. */
    suspend fun enqueue(command: PlayerCommand.Enqueue): OperationResult<Unit> =
        coordinators.enqueues.enqueue(command).also { result ->
            if (result is OperationResult.Success) {
                publisher.publish()
            }
        }

    /** Removes a place from the queue (`TRG-QUEUE-02`) and publishes what it changes, once saved. */
    suspend fun removeFromQueue(command: PlayerCommand.RemoveFromQueue): OperationResult<Unit> =
        coordinators.removals.remove(command).also { result ->
            if (result is OperationResult.Success) {
                publisher.publish()
            }
        }

    /** Moves a place within the queue (`TRG-QUEUE-03`) and publishes what it changes, once saved. */
    suspend fun reorderQueue(command: PlayerCommand.ReorderQueue): OperationResult<Unit> =
        coordinators.reorders.reorder(command).also { result ->
            when (result) {
                is OperationResult.Success -> publisher.publish()
                is OperationResult.Failure -> Unit
            }
        }

    /** Saves the listening point of the current track (US-024 RN-03), before another queue replaces its own. */
    suspend fun saveListeningPoint(): OperationResult<Unit> {
        if (player.mediaItemCount == 0) {
            return OperationResult.Failure(DomainError.NoActiveSession)
        }
        points.save()
        return OperationResult.Success(Unit)
    }

    fun release() = player.release()

    private inner class EngineListener : Player.Listener {
        private var wasPlayRequested = player.playWhenReady

        /**
         * The current track is prepared, but nothing in its file can be heard: the format is not supported or there is
         * no audio in it. The engine does not report an error, and would advance in silence (US-029 RN-02).
         */
        private val isInaudible: Boolean
            get() =
                player.mediaItemCount > 0 &&
                    (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED) &&
                    !player.currentTracks.isTypeSelected(C.TRACK_TYPE_AUDIO)

        override fun onPlayerError(error: PlaybackException) {
            skips.onTrackFailed(player.currentMediaItemIndex, isDamagedFile(error.errorCode, error.cause))
        }

        /** The engine went on by itself, to another track or repeating the same one. Precedes any error of it. */
        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int,
        ) {
            val hasFinishedTrack =
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            if (hasFinishedTrack && !skips.isNavigating) {
                skips.onTrackPassed()
            }
        }

        override fun onPlayWhenReadyChanged(
            playWhenReady: Boolean,
            reason: Int,
        ) {
            // The engine also gives the reasons of a loss when nothing was playing, like after a rejected order.
            val wasRequested = wasPlayRequested
            val isAudioLost = reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS && wasRequested
            wasPlayRequested = playWhenReady
            when {
                playWhenReady -> {
                    skips.onPlayRequestChanged(isRequested = true)
                    seeks.onPlaybackResumed()
                }
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY ->
                    outputLosses.onOutputLost(wasRequested)
                // Losing the audio focus mid-burst must not end up sounding when it settles.
                isAudioLost && skips.isNavigating -> skips.onPlayRequestChanged(isRequested = false)
                isAudioLost -> interruptions.onInterrupted()
                // Only when the engine was told to stop at the end of this track.
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM ->
                    skips.onTrackCompleted(player.currentMediaItemIndex)
            }
        }

        /** The system silences the track without pausing it, like during a call, or lets it sound again (US-027). */
        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            when {
                playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE -> interruptions.onAudioReturned()
                player.playWhenReady -> interruptions.onInterrupted()
            }
        }

        override fun onEvents(
            player: Player,
            events: Player.Events,
        ) {
            if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                reportTrackProgress()
            }
            if (player.isPlaying && !skips.isNavigating) {
                skips.protection.onSounding(Playthrough(skips.playthroughId, player.currentMediaItemIndex))
            }
            interruptions.onEngineChanged(isSounding = player.isPlaying && !skips.isNavigating)
            points.onSoundingChanged(publisher.status == PlaybackStatus.PLAYING)
            skips.updateEnd()
            publisher.publish()
        }

        private fun reportTrackProgress() {
            if (isInaudible) {
                skips.onTrackFailed(player.currentMediaItemIndex, isDamaged = true)
                return
            }
            when (player.playbackState) {
                Player.STATE_READY -> {
                    seeks.onEngineReady()
                    skips.onTrackReady(player.currentMediaItemIndex)
                }
                // Paused at the end by a seek, the last track only finishes once playback is resumed.
                Player.STATE_ENDED ->
                    if (!seeks.isHeldAtEnd) {
                        skips.onTrackCompleted(player.currentMediaItemIndex)
                    }
            }
        }
    }
}
