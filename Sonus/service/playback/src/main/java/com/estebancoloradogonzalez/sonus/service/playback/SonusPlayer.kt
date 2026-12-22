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
 * (blueprint §3 C-02, [RF-07]). Operates on the [PersistingPlayer] wrapper, so pausing through the
 * toggle persists the cut exactly like a C3 media button does. Hydrates the persisted session into the
 * player playlist, keeps [NowPlayingBus] in sync as the engine transitions, and enforces **continuity
 * over correctness**: a track that fails to decode is auto-skipped to the next one without stopping the
 * session (Invariant 6 / [RF-09], Escenario 10). Constructed by [PlaybackService] on the main thread so
 * the player is created with a valid `Looper`.
 */
class SonusPlayer(
    val player: Player,
    private val activePlaybackDao: ActivePlaybackDao,
    private val playbackStateDao: PlaybackStateDao,
    private val nowPlayingBus: NowPlayingBus,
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

    fun release() {
        player.release()
    }

    private inner class EngineListener : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            // Continuity over correctness ([RF-09]): skip the failing track, or stop if it was the last.
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
            } else {
                player.stop()
            }
        }

        override fun onEvents(
            player: Player,
            events: Player.Events,
        ) {
            publishState()
        }
    }

    private fun publishState() {
        val status = currentStatus()
        val positionMs = player.currentPosition
        val rawDuration = player.duration
        val durationMs = if (rawDuration > 0) rawDuration else 0L
        val currentIndex = player.currentMediaItemIndex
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
            player.playbackState == Player.STATE_IDLE -> PlaybackStatus.IDLE
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
            player.playbackState == Player.STATE_ENDED -> PlaybackStatus.STOPPED
            player.isPlaying -> PlaybackStatus.PLAYING
            player.playWhenReady -> PlaybackStatus.PREPARING
            else -> PlaybackStatus.PAUSED
        }
}
