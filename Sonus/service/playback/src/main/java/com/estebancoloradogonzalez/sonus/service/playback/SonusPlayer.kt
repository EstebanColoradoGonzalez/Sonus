package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Facade over [ExoPlayer] (ADR-002) that hosts the runtime side of the Playback Engine (blueprint §3
 * C-02, [RF-07]). Hydrates the persisted session into the player playlist, keeps [NowPlayingBus] in
 * sync as the engine transitions, and enforces **continuity over correctness**: a track that fails to
 * decode is auto-skipped to the next one without stopping the session (Invariant 6 / [RF-09],
 * Escenario 10). Constructed by [PlaybackService] on the main thread so the player is created with a
 * valid `Looper`.
 *
 * Slice A leans on ExoPlayer's built-in audio-focus and becoming-noisy handling (configured by the
 * service); full ducking/repeat/shuffle transport arrives in US-014+.
 */
class SonusPlayer(
    val exoPlayer: ExoPlayer,
    private val activePlaybackDao: ActivePlaybackDao,
    private val playbackStateDao: PlaybackStateDao,
    private val nowPlayingBus: NowPlayingBus,
    private val scope: CoroutineScope,
) {
    init {
        exoPlayer.addListener(EngineListener())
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
        exoPlayer.setMediaItems(items, startIndex, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun release() {
        exoPlayer.release()
    }

    private inner class EngineListener : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            // Continuity over correctness ([RF-09]): skip the failing track, or stop if it was the last.
            if (exoPlayer.hasNextMediaItem()) {
                exoPlayer.seekToNextMediaItem()
                exoPlayer.prepare()
            } else {
                exoPlayer.stop()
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
        val positionMs = exoPlayer.currentPosition
        val rawDuration = exoPlayer.duration
        val durationMs = if (rawDuration > 0) rawDuration else 0L
        val currentIndex = exoPlayer.currentMediaItemIndex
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
            exoPlayer.playbackState == Player.STATE_IDLE -> PlaybackStatus.IDLE
            exoPlayer.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
            exoPlayer.playbackState == Player.STATE_ENDED -> PlaybackStatus.STOPPED
            exoPlayer.isPlaying -> PlaybackStatus.PLAYING
            exoPlayer.playWhenReady -> PlaybackStatus.PREPARING
            else -> PlaybackStatus.PAUSED
        }
}
