package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Projects the live engine onto [NowPlayingBus] (`TRG-OBS-01`): the whole [NowPlayingState] after each
 * engine event and only the position while the track advances, without querying the database.
 */
class NowPlayingPublisher(
    private val player: Player,
    private val activePlaybackDao: ActivePlaybackDao,
    private val nowPlayingBus: NowPlayingBus,
    private val skips: TrackSkipCoordinator,
    private val seeks: TrackSeekCoordinator,
    private val scope: CoroutineScope,
) {
    private val ticker = PositionTicker(scope, ::publishPosition)
    private var publication: Job? = null

    val status: PlaybackStatus
        get() =
            when {
                skips.isNavigating -> PlaybackStatus.PREPARING
                skips.isQueueEnded -> PlaybackStatus.STOPPED
                seeks.isHeldAtEnd -> PlaybackStatus.PAUSED
                seeks.isRepositioning && player.playWhenReady -> PlaybackStatus.PLAYING
                seeks.isRepositioning -> PlaybackStatus.PAUSED
                player.playbackState == Player.STATE_IDLE -> PlaybackStatus.IDLE
                player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
                player.playbackState == Player.STATE_ENDED -> PlaybackStatus.STOPPED
                player.isPlaying -> PlaybackStatus.PLAYING
                player.playWhenReady -> PlaybackStatus.PREPARING
                else -> PlaybackStatus.PAUSED
            }

    fun publish() {
        val publishedStatus = status
        // During a burst the engine is checking other tracks, so its duration is not the displayed one.
        val engineDurationMs = player.duration.takeIf { it > 0 && !skips.isNavigating }
        val isHeldAtEnd = seeks.isHeldAtEnd
        val positionMs = skips.displayedPositionMs
        val currentIndex = skips.displayedIndex
        val isSeekable = engineDurationMs != null && player.isCurrentMediaItemSeekable
        val playthroughId = skips.playthroughId
        ticker.setAdvancing(publishedStatus == PlaybackStatus.PLAYING)
        // Only the latest event matters: an older one must not land after it.
        publication?.cancel()
        publication =
            scope.launch {
                val queue = activePlaybackDao.activeQueue()
                val currentTrack = queue.getOrNull(currentIndex)?.let { activePlaybackDao.trackViewById(it.trackId) }
                val durationMs = engineDurationMs ?: currentTrack?.durationMs ?: 0L
                nowPlayingBus.update(
                    NowPlayingState(
                        status = publishedStatus,
                        currentTrack = currentTrack,
                        positionMs = if (isHeldAtEnd) durationMs else positionMs,
                        durationMs = durationMs,
                        repeatMode = RepeatMode.OFF,
                        shuffleEnabled = false,
                        queueSize = queue.size,
                        isSeekable = isSeekable,
                        playthroughId = playthroughId,
                    ),
                )
            }
    }

    private fun publishPosition() {
        if (publication?.isActive != true) {
            nowPlayingBus.updatePosition(skips.displayedPositionMs)
        }
    }
}
