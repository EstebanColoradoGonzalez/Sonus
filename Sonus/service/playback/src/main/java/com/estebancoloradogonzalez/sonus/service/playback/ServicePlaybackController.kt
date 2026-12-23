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
        override suspend fun prepareAndPlay(startShuffled: Boolean) {
            val intent =
                Intent(context, PlaybackService::class.java).apply {
                    action = PlaybackService.ACTION_PLAY_CURRENT
                    putExtra(PlaybackService.EXTRA_START_SHUFFLED, startShuffled)
                }
            ContextCompat.startForegroundService(context, intent)
        }

        override suspend fun togglePlayPause() = send(PlaybackService.ACTION_TOGGLE_PLAY_PAUSE)

        override suspend fun skipToNext() = send(PlaybackService.ACTION_SKIP_TO_NEXT)

        override suspend fun skipToPrevious() = send(PlaybackService.ACTION_SKIP_TO_PREVIOUS)

        override suspend fun stop() = send(PlaybackService.ACTION_STOP)

        override suspend fun cycleRepeatMode() = send(PlaybackService.ACTION_CYCLE_REPEAT_MODE)

        override suspend fun toggleShuffle() = send(PlaybackService.ACTION_TOGGLE_SHUFFLE)

        override suspend fun seekTo(
            positionMs: Long,
            playthroughId: Long,
        ) = send(PlaybackService.ACTION_SEEK_TO) {
            putExtra(PlaybackService.EXTRA_POSITION_MS, positionMs)
            putExtra(PlaybackService.EXTRA_PLAYTHROUGH_ID, playthroughId)
        }

        /**
         * Uses a plain start: an order may end the queue or do nothing, and then the service never becomes
         * foreground, which `startForegroundService` would punish by crashing the app. It is allowed because
         * the order only comes from the visible player screen; Media3 promotes the service when it plays.
         */
        private fun send(
            orderAction: String,
            configure: Intent.() -> Unit = {},
        ) {
            val intent = Intent(context, PlaybackService::class.java).apply { action = orderAction }
            context.startService(intent.apply(configure))
        }

        override fun observeNowPlaying(): Flow<NowPlayingState> = nowPlayingBus.state
    }
