package com.estebancoloradogonzalez.sonus.service.playback

import android.app.Service
import android.content.pm.ServiceInfo
import androidx.core.app.ServiceCompat
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * "Play" on the notification starts the service promising the system that it will go to the foreground, and the system
 * closes the app if it does not get there. Media3 takes it as soon as something plays, but nothing will over an ended
 * queue, without the audio focus or once the session is gone. Main thread only.
 */
internal class ForegroundPromise(
    private val service: Service,
    private val notifications: PlaybackNotificationManager,
    private val policy: NotificationPolicy,
    private val scope: CoroutineScope,
) {
    private var isPending = false

    /** A button was pressed: unless Media3 goes to the foreground shortly, the service passes through it. */
    fun keep(player: Player) {
        if (player.playWhenReady) {
            return
        }
        isPending = true
        scope.launch {
            delay(WAIT_MS)
            if (isPending) {
                val isShown = player.playbackState != Player.STATE_IDLE && policy.allowsUpdate(isEngineIdle = false)
                passThrough(
                    if (isShown) {
                        ServiceCompat.STOP_FOREGROUND_DETACH
                    } else {
                        ServiceCompat.STOP_FOREGROUND_REMOVE
                    },
                )
            }
        }
    }

    /** Media3 took the service to the foreground. */
    fun onForeground() {
        isPending = false
    }

    /** Withdraws the controls of a session that no longer exists. [isPromised] tells whether the button promised it. */
    fun dismissControls(isPromised: Boolean) {
        if (isPromised) {
            passThrough(ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        notifications.withdraw()
    }

    private fun passThrough(stopMode: Int) {
        isPending = false
        ServiceCompat.startForeground(
            service,
            PlaybackNotificationManager.NOTIFICATION_ID,
            notifications.current(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        ServiceCompat.stopForeground(service, stopMode)
    }

    private companion object {
        /** Well below what the system waits for. */
        const val WAIT_MS = 1_000L
    }
}
