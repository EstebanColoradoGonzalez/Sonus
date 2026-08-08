package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground `mediaPlayback` host of the Playback Engine (blueprint C-02, ADR-007). A Media3
 * [MediaSessionService]: it owns the [ExoPlayer] and publishes a [MediaSession] so the engine survives
 * the UI ([RNF-04]) and Media3 manages the persistent transport notification ([RF-13]). Audio focus
 * and becoming-noisy are handled by ExoPlayer's built-ins ([RF-10]/[RF-11] baseline; full ducking is
 * US-014+). On [ACTION_PLAY_CURRENT] it hydrates and plays the persisted session (`TRG-PLAY-01`).
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    @Inject
    lateinit var activePlaybackDao: ActivePlaybackDao

    @Inject
    lateinit var playbackStateDao: PlaybackStateDao

    @Inject
    lateinit var nowPlayingBus: NowPlayingBus

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var mediaSession: MediaSession? = null
    private var sonusPlayer: SonusPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes =
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        // handleAudioFocus = true: ExoPlayer negotiates audio focus itself ([RF-10] baseline).
        val exoPlayer =
            ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        sonusPlayer = SonusPlayer(exoPlayer, activePlaybackDao, playbackStateDao, nowPlayingBus, scope)
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (intent?.action == ACTION_PLAY_CURRENT) {
            scope.launch { sonusPlayer?.prepareAndPlayCurrentSession() }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        sonusPlayer?.release()
        sonusPlayer = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_CURRENT = "com.estebancoloradogonzalez.sonus.service.playback.action.PLAY_CURRENT"
    }
}
