package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode

/**
 * [SkipEngine] over the raw Media3 [Player] (ADR-002). Operates below [PersistingPlayer], so its pauses
 * and seeks are internal moves and not intentions of the Listener.
 */
class Media3SkipEngine(
    private val player: Player,
) : SkipEngine {
    override val currentIndex: Int
        get() = player.currentMediaItemIndex

    override val currentPositionMs: Long
        get() = player.currentPosition

    override val itemCount: Int
        get() = player.mediaItemCount

    override val durationMs: Long
        get() = player.duration.coerceAtLeast(0L)

    override val isReady: Boolean
        get() = player.playbackState == Player.STATE_READY

    override val isSeekable: Boolean
        get() = player.isCurrentMediaItemSeekable

    override val isPlayRequested: Boolean
        get() = player.playWhenReady

    override var repeatMode: RepeatMode
        get() = player.repeatMode.toRepeatMode()
        set(value) {
            player.repeatMode = value.toMedia3RepeatMode()
        }

    override fun silence() {
        player.volume = SILENT_VOLUME
    }

    override fun restoreSound() {
        player.volume = FULL_VOLUME
    }

    override fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    override fun cue(index: Int) = moveTo(index, positionMs = 0L)

    override fun start(
        index: Int,
        positionMs: Long,
        play: Boolean,
    ) {
        moveTo(index, positionMs)
        restoreSound()
        player.playWhenReady = play
    }

    override fun stop() {
        player.playWhenReady = false
        player.stop()
        restoreSound()
    }

    override fun finish(index: Int) {
        player.playWhenReady = false
        moveTo(index, positionMs = 0L)
        restoreSound()
    }

    /** A failed track or a stop leaves the player idle, so it must be prepared again. */
    private fun moveTo(
        index: Int,
        positionMs: Long,
    ) {
        player.seekTo(index, positionMs)
        if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
        }
    }

    private companion object {
        const val SILENT_VOLUME = 0f
        const val FULL_VOLUME = 1f
    }
}
