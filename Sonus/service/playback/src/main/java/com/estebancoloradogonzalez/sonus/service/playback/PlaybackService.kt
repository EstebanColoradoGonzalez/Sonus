package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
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

    @Inject
    lateinit var sessionRepository: SessionRepository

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
        // Wrap the engine so pausing, skipping or seeking from any surface (C1 or C3 media buttons routed by the
        // MediaSession) goes through a single point (`TRG-PLAY-02` to `05`, §5.1).
        val session = SessionPersistenceCoordinator(activePlaybackDao, sessionRepository)
        val engine = Media3SkipEngine(exoPlayer)
        val skips = TrackSkipCoordinator(engine, session, scope)
        val seeks = TrackSeekCoordinator(engine, skips, session, scope)
        val persistingPlayer = PersistingPlayer(exoPlayer, session, skips, seeks, scope)
        val publisher =
            NowPlayingPublisher(persistingPlayer, activePlaybackDao, nowPlayingBus, skips, seeks, scope)
        sonusPlayer = SonusPlayer(persistingPlayer, activePlaybackDao, playbackStateDao, publisher, skips, seeks)
        mediaSession = MediaSession.Builder(this, persistingPlayer).build()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_PLAY_CURRENT -> scope.launch { sonusPlayer?.prepareAndPlayCurrentSession() }
            ACTION_TOGGLE_PLAY_PAUSE -> sonusPlayer?.togglePlayPause()
            ACTION_SKIP_TO_NEXT -> sonusPlayer?.skipToNext()
            ACTION_SKIP_TO_PREVIOUS -> sonusPlayer?.skipToPrevious()
            ACTION_SEEK_TO ->
                sonusPlayer?.seekTo(
                    positionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L),
                    playthroughId = intent.getLongExtra(EXTRA_PLAYTHROUGH_ID, 0L),
                )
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
        const val ACTION_TOGGLE_PLAY_PAUSE =
            "com.estebancoloradogonzalez.sonus.service.playback.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_SKIP_TO_NEXT = "com.estebancoloradogonzalez.sonus.service.playback.action.SKIP_TO_NEXT"
        const val ACTION_SKIP_TO_PREVIOUS =
            "com.estebancoloradogonzalez.sonus.service.playback.action.SKIP_TO_PREVIOUS"
        const val ACTION_SEEK_TO = "com.estebancoloradogonzalez.sonus.service.playback.action.SEEK_TO"
        const val EXTRA_POSITION_MS = "com.estebancoloradogonzalez.sonus.service.playback.extra.POSITION_MS"
        const val EXTRA_PLAYTHROUGH_ID =
            "com.estebancoloradogonzalez.sonus.service.playback.extra.PLAYTHROUGH_ID"
    }
}
