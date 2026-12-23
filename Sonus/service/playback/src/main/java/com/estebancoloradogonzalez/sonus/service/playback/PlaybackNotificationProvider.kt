package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList

/**
 * The notification of Media3 with its buttons in the order of US-026 RN-02: shuffle, previous, play or pause, next and
 * repeat. Collapsed, it keeps the three in the middle. From Android 13 on, the system places them by itself.
 */
@UnstableApi
internal class PlaybackNotificationProvider(
    context: Context,
    notificationId: Int,
    channelId: String,
) : DefaultMediaNotificationProvider(context, { notificationId }, channelId, R.string.playback_channel_name) {
    override fun getMediaButtons(
        session: MediaSession,
        playerCommands: Player.Commands,
        customLayout: ImmutableList<CommandButton>,
        showPauseButton: Boolean,
    ): ImmutableList<CommandButton> {
        val buttons = super.getMediaButtons(session, playerCommands, customLayout, showPauseButton)
        val (modes, transport) = buttons.partition { it.sessionCommand != null }
        return ImmutableList.copyOf(modes.take(1) + transport + modes.drop(1))
    }
}
