package com.estebancoloradogonzalez.sonus.service.playback

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Attends to the buttons of the system that Media3 does not have: shuffle and repeat (`TRG-ENV-03`). Each tap acts on
 * the live mode, as in the full player, so none is lost (US-026 RN-04). The rest of the orders go through the player of
 * the session, and [TransportControlsPlayer] says which ones are allowed.
 */
@OptIn(UnstableApi::class)
internal class MediaSessionCallback(
    private val onToggleShuffle: () -> Unit,
    private val onCycleRepeatMode: () -> Unit,
) : MediaSession.Callback {
    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult =
        MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            .setAvailableSessionCommands(
                SessionCommands.Builder().add(TOGGLE_SHUFFLE).add(CYCLE_REPEAT_MODE).build(),
            )
            .build()

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        val order =
            when (customCommand) {
                TOGGLE_SHUFFLE -> onToggleShuffle
                CYCLE_REPEAT_MODE -> onCycleRepeatMode
                else -> null
            }
        order?.invoke()
        val code = if (order == null) SessionError.ERROR_NOT_SUPPORTED else SessionResult.RESULT_SUCCESS
        return Futures.immediateFuture(SessionResult(code))
    }

    companion object {
        val TOGGLE_SHUFFLE =
            SessionCommand("com.estebancoloradogonzalez.sonus.service.playback.TOGGLE_SHUFFLE", Bundle.EMPTY)
        val CYCLE_REPEAT_MODE =
            SessionCommand("com.estebancoloradogonzalez.sonus.service.playback.CYCLE_REPEAT_MODE", Bundle.EMPTY)
    }
}
