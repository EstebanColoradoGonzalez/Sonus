package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

/**
 * Keeps "next" and "previous" available while there is a queue. Media3 withdraws "next" on the last track
 * and "previous" on the first, but here both have an effect at the edges: ending the queue and restarting
 * the track (US-015 RN-03/RN-08).
 */
@OptIn(UnstableApi::class)
class SkipCommandsPlayer(
    delegate: Player,
) : ForwardingPlayer(delegate) {
    private val commandListeners = mutableMapOf<Player.Listener, Player.Listener>()

    override fun getAvailableCommands(): Player.Commands = super.getAvailableCommands().withSkips()

    override fun isCommandAvailable(command: Int): Boolean = availableCommands.contains(command)

    /**
     * [ForwardingPlayer] hands listeners the commands of the wrapped player, so each one is paired with
     * another that corrects them right after.
     */
    override fun addListener(listener: Player.Listener) {
        super.addListener(listener)
        val corrector =
            object : Player.Listener {
                override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
                    listener.onAvailableCommandsChanged(availableCommands.withSkips())
                }
            }
        commandListeners[listener] = corrector
        super.addListener(corrector)
    }

    override fun removeListener(listener: Player.Listener) {
        super.removeListener(listener)
        commandListeners.remove(listener)?.let { super.removeListener(it) }
    }

    private fun Player.Commands.withSkips(): Player.Commands =
        buildUpon()
            .addIf(Player.COMMAND_SEEK_TO_NEXT, !currentTimeline.isEmpty)
            .addIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, !currentTimeline.isEmpty)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS, !currentTimeline.isEmpty)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, !currentTimeline.isEmpty)
            .build()
}
