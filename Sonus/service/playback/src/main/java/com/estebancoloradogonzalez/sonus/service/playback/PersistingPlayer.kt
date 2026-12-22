package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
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
 * - **Next/previous** are resolved by [TrackSkipCoordinator] (`TRG-PLAY-03`/`04`) instead of Media3.
 */
@OptIn(UnstableApi::class)
class PersistingPlayer(
    delegate: Player,
    private val session: SessionPersistenceCoordinator,
    private val skips: TrackSkipCoordinator,
    private val scope: CoroutineScope,
) : ForwardingPlayer(delegate) {
    private val commandListeners = mutableMapOf<Player.Listener, Player.Listener>()

    override fun pause() {
        // During a burst the destination is still unknown: the coordinator persists the pause over it.
        val persists = playWhenReady && !skips.isNavigating
        val positionMs = currentPosition
        val currentIndex = currentMediaItemIndex
        skips.onPauseRequested()
        super.pause()
        if (persists) {
            scope.launch { session.persistPause(positionMs = positionMs, currentIndex = currentIndex) }
        }
    }

    override fun seekToNext() = skips.skip(SkipDirection.NEXT)

    override fun seekToNextMediaItem() = skips.skip(SkipDirection.NEXT)

    override fun seekToPrevious() = skips.skip(SkipDirection.PREVIOUS)

    override fun seekToPreviousMediaItem() = skips.skip(SkipDirection.PREVIOUS)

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

    /**
     * Media3 withdraws "next" on the last track and "previous" on the first, but here both have an effect
     * at the edges: ending the queue and restarting the track (US-015 RN-03/RN-08).
     */
    private fun Player.Commands.withSkips(): Player.Commands =
        buildUpon()
            .addIf(Player.COMMAND_SEEK_TO_NEXT, !currentTimeline.isEmpty)
            .addIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, !currentTimeline.isEmpty)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS, !currentTimeline.isEmpty)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, !currentTimeline.isEmpty)
            .build()
}
