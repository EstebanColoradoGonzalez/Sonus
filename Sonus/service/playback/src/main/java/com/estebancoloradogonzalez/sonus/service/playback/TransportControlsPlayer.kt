package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction

/**
 * Shows the [androidx.media3.session.MediaSession] the same state as the full player, and only the orders that have an
 * effect in it (US-026 RN-03). Media3 rejects the ones that are not available whoever sends them, so this is also what
 * keeps other apps from changing the queue, the speed or the volume (US-026 RN-05).
 *
 * The state of the engine is not enough: it is paused, or idle for a moment, while tracks are checked in silence.
 */
@OptIn(UnstableApi::class)
internal class TransportControlsPlayer(
    delegate: Player,
    private val controls: () -> TransportControls,
) : ForwardingPlayer(delegate) {
    private val correctors = mutableMapOf<Player.Listener, Corrector>()

    override fun getAvailableCommands(): Player.Commands {
        val current = controls()
        val hasSession = current.skips != null
        val canSkipBack = current.skips?.isPreviousEnabled == true
        val canSkipForward = current.skips?.isNextEnabled == true
        return Player.Commands.Builder()
            .addAll(ALWAYS_AVAILABLE)
            .addIf(Player.COMMAND_PLAY_PAUSE, current.toggle != ToggleAction.NONE)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS, canSkipBack)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, canSkipBack)
            .addIf(Player.COMMAND_SEEK_TO_NEXT, canSkipForward)
            .addIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, canSkipForward)
            .addIf(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM, current.canSeek)
            .addIf(Player.COMMAND_SET_SHUFFLE_MODE, hasSession)
            .addIf(Player.COMMAND_SET_REPEAT_MODE, hasSession)
            .build()
    }

    override fun isCommandAvailable(command: Int): Boolean = availableCommands.contains(command)

    /**
     * A track being prepared is shown as ready but not advancing. As buffering, the system would put a progress
     * indicator where "pause" must be.
     */
    override fun getPlaybackState(): Int =
        if (controls().isTrackActive) {
            Player.STATE_READY
        } else {
            super.getPlaybackState()
        }

    override fun getPlayWhenReady(): Boolean = controls().toggle == ToggleAction.PAUSE

    override fun isPlaying(): Boolean = controls().isAdvancing

    /**
     * Tells the listeners what changed without an event of the engine. Returns whether the available commands did. To
     * be called after any change.
     */
    fun refresh(): Boolean = correctors.values.toList().map { it.refresh() }.any { it }

    /**
     * [ForwardingPlayer] hands listeners the state of the wrapped player, so each one is paired with another that
     * corrects it right after.
     */
    override fun addListener(listener: Player.Listener) {
        super.addListener(listener)
        val corrector = Corrector(listener)
        correctors[listener] = corrector
        super.addListener(corrector)
    }

    override fun removeListener(listener: Player.Listener) {
        super.removeListener(listener)
        correctors.remove(listener)?.let { super.removeListener(it) }
    }

    private inner class Corrector(
        private val listener: Player.Listener,
    ) : Player.Listener {
        private var toldCommands = availableCommands
        private var toldState = playbackState
        private var toldPlayWhenReady = playWhenReady
        private var toldIsPlaying = isPlaying

        override fun onAvailableCommandsChanged(availableCommands: Player.Commands) = tellCommands()

        override fun onPlaybackStateChanged(playbackState: Int) = tellState()

        override fun onPlayWhenReadyChanged(
            playWhenReady: Boolean,
            reason: Int,
        ) = tellPlayWhenReady(reason)

        override fun onIsPlayingChanged(isPlaying: Boolean) = tellIsPlaying()

        fun refresh(): Boolean {
            val haveCommandsChanged = toldCommands != availableCommands
            if (haveCommandsChanged) {
                tellCommands()
            }
            if (toldState != playbackState) {
                tellState()
            }
            if (toldPlayWhenReady != playWhenReady) {
                tellPlayWhenReady(Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            }
            if (toldIsPlaying != isPlaying) {
                tellIsPlaying()
            }
            return haveCommandsChanged
        }

        private fun tellCommands() {
            toldCommands = this@TransportControlsPlayer.availableCommands
            listener.onAvailableCommandsChanged(toldCommands)
        }

        private fun tellState() {
            toldState = this@TransportControlsPlayer.playbackState
            listener.onPlaybackStateChanged(toldState)
        }

        private fun tellPlayWhenReady(reason: Int) {
            toldPlayWhenReady = this@TransportControlsPlayer.playWhenReady
            listener.onPlayWhenReadyChanged(toldPlayWhenReady, reason)
        }

        private fun tellIsPlaying() {
            toldIsPlaying = this@TransportControlsPlayer.isPlaying
            listener.onIsPlayingChanged(toldIsPlaying)
        }
    }

    private companion object {
        /** Reading what is playing, and stopping it, which is also how the notification is dismissed. */
        val ALWAYS_AVAILABLE: Player.Commands =
            Player.Commands.Builder()
                .addAll(
                    Player.COMMAND_STOP,
                    Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                    Player.COMMAND_GET_TIMELINE,
                    Player.COMMAND_GET_METADATA,
                    Player.COMMAND_GET_AUDIO_ATTRIBUTES,
                    Player.COMMAND_GET_VOLUME,
                    Player.COMMAND_GET_DEVICE_VOLUME,
                )
                .build()
    }
}
