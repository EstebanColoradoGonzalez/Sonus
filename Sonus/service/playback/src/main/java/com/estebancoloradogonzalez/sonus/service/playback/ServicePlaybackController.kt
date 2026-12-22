package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service-host adapter for the domain [PlaybackController] port (blueprint §3 C-02, [RF-07]). Not a
 * data-layer repository (so it does not carry the `Impl` suffix, coding-standards §2.3): it is the
 * bridge that starts the Foreground [PlaybackService] — which hydrates and plays the already-persisted
 * session (`TRG-PLAY-01`) — and exposes the process-wide [NowPlayingBus] as the now-playing stream
 * (`TRG-OBS-01`).
 */
@Singleton
class ServicePlaybackController
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val nowPlayingBus: NowPlayingBus,
    ) : PlaybackController {
        override suspend fun prepareAndPlay() {
            val intent =
                Intent(context, PlaybackService::class.java).apply {
                    action = PlaybackService.ACTION_PLAY_CURRENT
                }
            ContextCompat.startForegroundService(context, intent)
        }

        override suspend fun togglePlayPause() {
            val intent =
                Intent(context, PlaybackService::class.java).apply {
                    action = PlaybackService.ACTION_TOGGLE_PLAY_PAUSE
                }
            ContextCompat.startForegroundService(context, intent)
        }

        override fun observeNowPlaying(): Flow<NowPlayingState> = nowPlayingBus.state
    }
