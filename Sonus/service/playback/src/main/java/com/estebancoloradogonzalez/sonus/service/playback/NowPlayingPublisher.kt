package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Projects the live engine onto [NowPlayingBus] (`TRG-OBS-01`): the whole [NowPlayingState] after each
 * engine event and only the position while the track advances, without querying the database. Between two tracks the
 * first one stays until the other can be played (US-025 Scenario 4).
 */
class NowPlayingPublisher(
    private val player: Player,
    private val loadedQueue: LoadedQueue,
    private val nowPlayingBus: NowPlayingBus,
    private val coordinators: PlaybackCoordinators,
    private val scope: CoroutineScope,
) {
    private val skips = coordinators.skips
    private val seeks = coordinators.seeks
    private val ticker = PositionTicker(scope, onTick = ::publishPosition)
    private var publication: Job? = null

    val status: PlaybackStatus
        get() =
            when {
                coordinators.interruptions.isWaiting -> PlaybackStatus.INTERRUPTED
                // Its file is still being checked, but it can already be played (US-030 RN-09).
                skips.isRestoring && !skips.isPlaybackExpected -> PlaybackStatus.PAUSED
                skips.isNavigating -> PlaybackStatus.PREPARING
                skips.closure.isQueueEnded -> PlaybackStatus.QUEUE_ENDED
                skips.closure.stoppedAt != null -> PlaybackStatus.STOPPED
                seeks.isHeldAtEnd -> PlaybackStatus.PAUSED
                seeks.isRepositioning && player.playWhenReady -> PlaybackStatus.PLAYING
                seeks.isRepositioning -> PlaybackStatus.PAUSED
                player.playbackState == Player.STATE_IDLE -> PlaybackStatus.IDLE
                player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
                player.playbackState == Player.STATE_ENDED -> PlaybackStatus.QUEUE_ENDED
                player.isPlaying -> PlaybackStatus.PLAYING
                player.playWhenReady -> PlaybackStatus.PREPARING
                else -> PlaybackStatus.PAUSED
            }

    /** Whether the saved session is awaited; not anymore once another queue is about to be played (US-030 RN-10). */
    val isRestorationAwaited: Boolean
        get() = nowPlayingBus.state.value.isRestoring

    /** Whether the current track, already prepared, allows moving within it. */
    private val isSeekable: Boolean
        get() =
            skips.displayedPoint.durationMs > 0 &&
                !skips.isNavigating &&
                skips.closure.isOpen &&
                player.isCurrentMediaItemSeekable

    /**
     * What the controls of the system offer right now. Unlike [NowPlayingBus], it does not wait for the database: two
     * quick taps are told apart (US-026 RN-04).
     */
    val controls: TransportControls
        get() =
            status.toTransportControls(
                repeatMode = player.repeatMode.toRepeatMode(),
                canContinue = nowPlayingBus.state.value.canContinueQueue,
                isSeekable = isSeekable,
            )

    /** Publishes again when a track that could continue an ended queue leaves the library (US-020 RN-06). */
    fun observeQueue() {
        scope.launch {
            loadedQueue.changes.collect {
                if (skips.closure.canContinue) {
                    publish()
                }
            }
        }
    }

    /**
     * Keeps the current track as the library has it, for example after a scan, leaving the rest untouched (US-040
     * Scenario 9). Once it leaves the library it stays as it was until the next publication (US-023 RN-09).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun followCurrentTrack() {
        val shown = nowPlayingBus.state.map { it.currentTrack }.distinctUntilChanged()
        scope.launch {
            shown.map { it?.id }.distinctUntilChanged()
                .flatMapLatest { trackId ->
                    // Compared again with each publication, which may have read it before the change.
                    trackId?.let { combine(shown, loadedQueue.trackViews(it)) { _, saved -> saved } } ?: emptyFlow()
                }
                .filterNotNull()
                .collect(nowPlayingBus::refreshTrack)
        }
    }

    /** Publishes again a session that is loaded, because what the library says of its track may have changed. */
    fun publishLoaded() {
        if (player.mediaItemCount > 0) {
            publish()
        }
    }

    fun publish() {
        val publishedStatus = status
        val shown = nowPlayingBus.state.value
        if (skips.isBetweenTracks && shown.currentTrack != null) {
            ticker.setAdvancing(false)
            publication?.cancel()
            nowPlayingBus.update(shown.copy(status = publishedStatus))
            return
        }
        val point = skips.displayedPoint
        val engineDurationMs = point.durationMs.takeIf { it > 0 }
        val isHeldAtEnd = seeks.isHeldAtEnd
        val canSeek = isSeekable
        val playthroughId = skips.playthroughId
        val repeatMode = player.repeatMode.toRepeatMode()
        val isShuffled = player.shuffleModeEnabled
        val following = skips.followingAfterEnd
        ticker.setAdvancing(publishedStatus == PlaybackStatus.PLAYING)
        // Only the latest event matters: an older one must not land after it.
        publication?.cancel()
        publication =
            scope.launch {
                val queue = loadedQueue.items()
                val currentTrack = queue.getOrNull(point.index)?.let { loadedQueue.trackView(it.trackId) }
                val durationMs = engineDurationMs ?: currentTrack?.durationMs ?: 0L
                nowPlayingBus.update(
                    NowPlayingState(
                        status = publishedStatus,
                        currentTrack = currentTrack,
                        positionMs = if (isHeldAtEnd) durationMs else point.positionMs,
                        durationMs = durationMs,
                        repeatMode = repeatMode,
                        shuffleEnabled = isShuffled,
                        queueSize = queue.count { it != null },
                        isSeekable = canSeek,
                        playthroughId = playthroughId,
                        canContinueQueue =
                            following.any { queue.getOrNull(it)?.availability == TrackAvailability.AVAILABLE },
                        currentQueueItemId = queue.getOrNull(point.index)?.queueItemId,
                    ),
                )
            }
    }

    private fun publishPosition() {
        if (publication?.isActive != true) {
            nowPlayingBus.updatePosition(skips.displayedPoint.positionMs)
        }
    }
}
