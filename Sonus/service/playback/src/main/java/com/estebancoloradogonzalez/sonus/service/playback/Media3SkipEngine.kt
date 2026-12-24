package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode

/**
 * [SkipEngine] over the raw Media3 [ExoPlayer] (ADR-002). Operates below [PersistingPlayer], so its pauses
 * and seeks are internal moves and not intentions of the Listener.
 */
@Suppress("TooManyFunctions") // One function per operation of the engine.
@OptIn(UnstableApi::class)
class Media3SkipEngine(
    private val player: ExoPlayer,
) : SkipEngine {
    private var reloadCount = 0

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

    override val isInterrupted: Boolean
        get() =
            player.playWhenReady &&
                player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS

    override var repeatMode: RepeatMode
        get() = player.repeatMode.toRepeatMode()
        set(value) {
            player.repeatMode = value.toMedia3RepeatMode()
        }

    /** Kept only by the player, which reports it through its timeline. */
    override var shuffledOrder: QueueOrder?
        get() {
            if (!player.shuffleModeEnabled) {
                return null
            }
            val timeline = player.currentTimeline
            val positions =
                generateSequence(timeline.getFirstWindowIndex(true)) {
                    timeline.getNextWindowIndex(it, Player.REPEAT_MODE_OFF, true)
                }.takeWhile { it != C.INDEX_UNSET }
            return QueueOrder(positions.toList())
        }
        set(value) {
            // The order goes first, so the player never follows a random one of its own.
            value?.let { player.setShuffleOrder(DefaultShuffleOrder(it.positions.toIntArray(), SHUFFLE_SEED)) }
            player.shuffleModeEnabled = value != null
        }

    override var endsWithCurrent: Boolean
        get() = player.pauseAtEndOfMediaItems
        set(value) {
            player.pauseAtEndOfMediaItems = value
        }

    override fun load(
        uris: List<String>,
        index: Int,
    ) = player.setMediaItems(uris.map(MediaItem::fromUri), index, 0L)

    override fun silence() {
        player.volume = SILENT_VOLUME
    }

    override fun restoreSound() {
        player.volume = FULL_VOLUME
    }

    override fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    override fun insert(
        insertion: QueueInsertion,
        uri: String,
    ) {
        player.addMediaItem(insertion.index, MediaItem.fromUri(uri))
        if (player.shuffleModeEnabled) {
            // The player has placed it at random.
            shuffledOrder = insertion.order
        }
    }

    /** The player keeps the order of the others by itself, also the random one. */
    override fun remove(removal: QueueRemoval) = player.removeMediaItem(removal.index)

    override fun move(move: QueueMove) {
        if (player.shuffleModeEnabled) {
            shuffledOrder = move.order
        } else {
            player.moveMediaItem(move.from, move.to)
        }
    }

    /** With the same address the player would keep what it has, so each time the item is told apart by its key. */
    override fun reload(
        index: Int,
        uri: String,
    ) {
        val order = shuffledOrder
        val item = MediaItem.Builder().setUri(uri).setCustomCacheKey("$RELOAD_KEY${reloadCount++}").build()
        player.replaceMediaItem(index, item)
        // The player takes the item for a new one, and places it at random.
        order?.let { shuffledOrder = it }
    }

    override fun cue(index: Int) = moveTo(index, positionMs = 0L)

    override fun play() {
        // The player claims the audio back even when the value does not change.
        if (!isInterrupted) {
            player.playWhenReady = true
        }
    }

    override fun pause() {
        player.playWhenReady = false
    }

    /** Media3 only lets the audio go when it stops, or when it no longer has to manage it. */
    override fun releaseAudio() {
        player.setAudioAttributes(player.audioAttributes, false)
        player.setAudioAttributes(player.audioAttributes, true)
    }

    override fun start(
        index: Int,
        positionMs: Long,
        play: Boolean,
    ) {
        moveTo(index, positionMs)
        restoreSound()
        if (play) {
            play()
        } else {
            pause()
        }
    }

    override fun stop() {
        player.playWhenReady = false
        player.stop()
        restoreSound()
    }

    override fun finish(
        index: Int,
        isPrepared: Boolean,
    ) {
        player.playWhenReady = false
        if (isPrepared) {
            moveTo(index, positionMs = 0L)
        } else {
            player.stop()
            player.seekTo(index, 0L)
        }
        restoreSound()
    }

    override fun clear() {
        stop()
        endsWithCurrent = false
        player.clearMediaItems()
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
        const val RELOAD_KEY = "reload-"
        const val SILENT_VOLUME = 0f
        const val FULL_VOLUME = 1f

        /** Only used by the player to place added tracks, which [insert] corrects right away. */
        const val SHUFFLE_SEED = 0L
    }
}
