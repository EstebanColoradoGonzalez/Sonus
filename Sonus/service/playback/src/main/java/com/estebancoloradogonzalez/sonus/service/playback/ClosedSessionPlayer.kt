package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

/**
 * Gives stopping, and playing over a closed session, the meaning they have for the Listener (US-017), through
 * [TrackStopCoordinator]. Media3 would prepare and play whatever the engine holds, which also repeats the
 * last track of an ended queue (US-015 RN-08). Dismissing the notification arrives here as a stop.
 */
@OptIn(UnstableApi::class)
class ClosedSessionPlayer(
    delegate: Player,
    private val skips: TrackSkipCoordinator,
    private val stops: TrackStopCoordinator,
) : ForwardingPlayer(delegate) {
    override fun play() {
        when {
            // The session was closed with its queue (US-021 RN-08): a media button must not start an empty player.
            mediaItemCount == 0 -> Unit
            // The audio is claimed only once, when the restored track is ready (US-030).
            skips.isRestoring -> skips.onPlayRequestChanged(isRequested = true)
            skips.closure.isOpen -> super.play()
            skips.isNavigating -> skips.onPlayRequestChanged(isRequested = true)
            else -> stops.resume()
        }
    }

    override fun setPlayWhenReady(playWhenReady: Boolean) {
        if (playWhenReady) {
            play()
        } else {
            super.setPlayWhenReady(false)
        }
    }

    /** The system prepares an idle player before playing it; over a closed session, [play] takes care. */
    override fun prepare() {
        if (skips.closure.isOpen && mediaItemCount > 0) {
            super.prepare()
        }
    }

    override fun stop() = stops.stop()
}
