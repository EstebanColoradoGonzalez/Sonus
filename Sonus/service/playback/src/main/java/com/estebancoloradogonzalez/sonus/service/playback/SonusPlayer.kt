package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.core.domain.model.toToggleAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Facade over the Media3 [Player] (ADR-002) that hosts the runtime side of the Playback Engine
 * (blueprint §3 C-02, [RF-07]). Operates on the [PersistingPlayer] wrapper, so pausing or skipping from
 * here behaves exactly like a C3 media button does. Hydrates the persisted session into the player
 * playlist, keeps [NowPlayingBus] in sync as the engine transitions, and reports ready, failed and
 * finished tracks to [TrackSkipCoordinator], which enforces **continuity over correctness** (Invariant 6
 * / [RF-09]). Constructed by [PlaybackService] on the main thread so the player is created with a valid
 * `Looper`.
 */
class SonusPlayer(
    val player: Player,
    private val activePlaybackDao: ActivePlaybackDao,
    private val playbackStateDao: PlaybackStateDao,
    private val nowPlayingBus: NowPlayingBus,
    private val skips: TrackSkipCoordinator,
    private val scope: CoroutineScope,
) {
    init {
        player.addListener(EngineListener())
    }

    /**
     * Loads the persisted queue (in `playbackPosition` order) into the player, positioned at
     * `PlaybackState.currentQueueItemId` and `positionMs`, and starts playback sub-second ([RNF-02],
     * §5.1). A `PODCAST` start resumes from its persisted `positionMs` (Escenario 6).
     */
    suspend fun prepareAndPlayCurrentSession() {
        val queue = activePlaybackDao.activeQueue()
        if (queue.isEmpty()) {
            return
        }
        val state = playbackStateDao.get()
        val startIndex = queue.indexOfFirst { it.queueItemId == state?.currentQueueItemId }.coerceAtLeast(0)
        val startPositionMs = state?.positionMs ?: 0L
        val items = queue.map { MediaItem.fromUri(it.uri) }
        skips.onSessionLoaded(startIndex)
        player.setMediaItems(items, startIndex, startPositionMs)
        player.prepare()
        player.playWhenReady = true
    }

    /**
     * Toggles the engine between `PLAYING` and `PAUSED` over the current session (`TRG-PLAY-02`,
     * §5.1). The branch is resolved by the pure [toToggleAction] policy from the live [PlaybackStatus]:
     * pausing persists the cut through [PersistingPlayer.pause]; resuming just plays; with no active
     * session it is a safe no-op (Escenario 4). Idempotent over the live state, so bursts converge to
     * the final state without queueing intermediate transitions (coalescence, contract §4.1).
     */
    fun togglePlayPause() {
        when (currentStatus().toToggleAction()) {
            ToggleAction.PAUSE -> player.pause()
            ToggleAction.PLAY -> player.play()
            ToggleAction.NONE -> Unit
        }
    }

    /** Skips forward (`TRG-PLAY-03`) through the path shared by every surface. */
    fun skipToNext() = player.seekToNext()

    /** Restarts or skips back (`TRG-PLAY-04`) through the path shared by every surface. */
    fun skipToPrevious() = player.seekToPrevious()

    fun release() {
        player.release()
    }

    private inner class EngineListener : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            skips.onTrackFailed(player.currentMediaItemIndex)
        }

        override fun onPlayWhenReadyChanged(
            playWhenReady: Boolean,
            reason: Int,
        ) {
            // Losing the audio output or focus mid-burst must not end up sounding when it settles.
            val isInterruption =
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY ||
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS
            when {
                playWhenReady -> skips.onPlaybackResumed()
                isInterruption && skips.isNavigating -> skips.onPauseRequested()
            }
        }

        override fun onEvents(
            player: Player,
            events: Player.Events,
        ) {
            if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                reportTrackProgress()
            }
            publishState()
        }
    }

    private fun reportTrackProgress() {
        when (player.playbackState) {
            Player.STATE_READY -> skips.onTrackReady(player.currentMediaItemIndex)
            Player.STATE_ENDED -> skips.onQueueCompleted(player.currentMediaItemIndex)
        }
    }

    private fun publishState() {
        val status = currentStatus()
        val positionMs = skips.displayedPositionMs
        val rawDuration = player.duration
        val durationMs = if (rawDuration > 0) rawDuration else 0L
        val currentIndex = skips.displayedIndex
        scope.launch {
            val queue = activePlaybackDao.activeQueue()
            val currentTrack = queue.getOrNull(currentIndex)?.let { activePlaybackDao.trackViewById(it.trackId) }
            nowPlayingBus.update(
                NowPlayingState(
                    status = status,
                    currentTrack = currentTrack,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    repeatMode = RepeatMode.OFF,
                    shuffleEnabled = false,
                    queueSize = queue.size,
                ),
            )
        }
    }

    private fun currentStatus(): PlaybackStatus =
        when {
            skips.isNavigating -> PlaybackStatus.PREPARING
            skips.isQueueEnded -> PlaybackStatus.STOPPED
            player.playbackState == Player.STATE_IDLE -> PlaybackStatus.IDLE
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
            player.playbackState == Player.STATE_ENDED -> PlaybackStatus.STOPPED
            player.isPlaying -> PlaybackStatus.PLAYING
            player.playWhenReady -> PlaybackStatus.PREPARING
            else -> PlaybackStatus.PAUSED
        }
}
