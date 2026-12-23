package com.estebancoloradogonzalez.sonus.service.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Identity of the playback notification: its icon and its channel (US-025 RN-08). Media3 builds it and keeps it up to
 * date; here it is only configured, and withdrawn when there is no session left behind it.
 */
@OptIn(UnstableApi::class)
class PlaybackNotificationManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val notificationManager = context.getSystemService(NotificationManager::class.java)

        /**
         * Leaves the notifications as they must be when the process starts: a session does not survive it, so the
         * notification of a previous one controls nothing. The channel Media3 created in earlier versions is removed.
         */
        fun onProcessStarted() {
            notificationManager.deleteNotificationChannel(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)
            ensureChannel()
            withdraw()
        }

        fun createProvider(): MediaNotification.Provider =
            DefaultMediaNotificationProvider.Builder(context)
                .setNotificationId(NOTIFICATION_ID)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.playback_channel_name)
                .build()
                .apply { setSmallIcon(R.drawable.ic_notification) }

        /** The notification as it is shown now, or a blank one to put the service in the foreground for a moment. */
        fun current(): Notification =
            notificationManager.activeNotifications.firstOrNull { it.id == NOTIFICATION_ID }?.notification
                ?: NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setSilent(true)
                    .build()

        fun withdraw() = notificationManager.cancel(NOTIFICATION_ID)

        /** Low importance: it makes no sound and does not vibrate. */
        private fun ensureChannel() {
            val name = context.getString(R.string.playback_channel_name)
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW)
            channel.setShowBadge(false)
            notificationManager.createNotificationChannel(channel)
        }

        companion object {
            const val NOTIFICATION_ID = DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
            private const val CHANNEL_ID = "playback"
        }
    }
