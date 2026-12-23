package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
import com.estebancoloradogonzalez.sonus.core.domain.model.isTrackEnd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * [ForwardingPlayer] where the transport intentions of every surface converge. The
 * [androidx.media3.session.MediaSession] is built on this wrapper, so an order from the Full Player
 * relayed by [SonusPlayer] (C1) and one from the notification, lockscreen or headset buttons routed by
 * the session (C3) follow the same path:
 *
 * - **Pause** persists the exact cut (`TRG-PLAY-02`, §5.1) on [scope] after delegating, reading the
 *   position/index up front. A pause while already paused is skipped (idempotent — coalescence, contract
 *   §4.1). Resuming (`play`) is a transient transition and is **not** persisted ([RNF-05]).
 * - **Play** finishes the wait for another app (US-027), which [InterruptionCoordinator] limits.
 * - **Next/previous** are resolved by [TrackSkipCoordinator] (`TRG-PLAY-03`/`04`) instead of Media3.
 * - **Stopping**, and playing over a closed session, are resolved below by [ClosedSessionPlayer]
 *   (`TRG-PLAY-06`).
 * - **Seeking** within the current track is resolved by [TrackSeekCoordinator] (`TRG-PLAY-05`).
 * - **Repeat mode** changes are resolved by [TrackRepeatCoordinator] (`TRG-PLAY-07`).
 * - **Shuffle** is resolved by [TrackShuffleCoordinator] (`TRG-PLAY-08`).
 */
@OptIn(UnstableApi::class)
class PersistingPlayer(
    delegate: Player,
    private val session: SessionPersistenceCoordinator,
    private val coordinators: PlaybackCoordinators,
    private val scope: CoroutineScope,
) : ForwardingPlayer(delegate) {
    private val skips = coordinators.skips
    private val seeks = coordinators.seeks

    override fun play() {
        coordinators.interruptions.onPlayOrdered()
        super.play()
    }

    override fun pause() {
        // During a burst the destination is still unknown: the coordinator persists the pause over it.
        val persists = playWhenReady && !skips.isNavigating
        val positionMs = currentPosition
        val currentIndex = currentMediaItemIndex
        val isListeningPoint = isCurrentMediaItemSeekable && !isTrackEnd(positionMs, duration)
        skips.onPlayRequestChanged(isRequested = false)
        super.pause()
        if (persists) {
            scope.launch { session.persistPause(positionMs, currentIndex, isListeningPoint) }
        }
    }

    override fun seekToNext() = skips.skip(SkipDirection.NEXT)

    override fun seekToNextMediaItem() = skips.skip(SkipDirection.NEXT)

    override fun seekToPrevious() = skips.skip(SkipDirection.PREVIOUS)

    override fun seekToPreviousMediaItem() = skips.skip(SkipDirection.PREVIOUS)

    override fun setRepeatMode(repeatMode: Int) = coordinators.repeats.changeTo(repeatMode.toRepeatMode())

    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) = coordinators.shuffles.changeTo(shuffleModeEnabled)

    override fun seekTo(positionMs: Long) = seeks.seek(positionMs)

    override fun seekTo(
        mediaItemIndex: Int,
        positionMs: Long,
    ) {
        if (mediaItemIndex == currentMediaItemIndex) {
            seeks.seek(positionMs)
        } else {
            super.seekTo(mediaItemIndex, positionMs)
        }
    }
}
