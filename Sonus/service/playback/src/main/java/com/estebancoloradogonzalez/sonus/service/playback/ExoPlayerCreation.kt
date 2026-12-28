package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import java.io.IOException

/**
 * Creates the audio engine. It opens the next track ahead of time, so the files that [isUnplayable] says cannot be
 * played are refused here (US-029 RN-05); it is asked from the thread that loads them. [awaitOpenable] holds that
 * thread while the file is being written (US-031 RN-09).
 */
@OptIn(UnstableApi::class)
internal fun createExoPlayer(
    context: Context,
    isUnplayable: (uri: String) -> Boolean,
    awaitOpenable: (uri: String) -> Unit,
): ExoPlayer {
    val audioAttributes =
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
    val dataSourceFactory =
        ResolvingDataSource.Factory(DefaultDataSource.Factory(context)) { request ->
            awaitOpenable(request.uri.toString())
            if (isUnplayable(request.uri.toString())) {
                throw IOException("The track is already known not to be playable")
            }
            request
        }
    // handleAudioFocus = true: ExoPlayer negotiates audio focus itself, and lowers the volume ([RF-10]).
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(
            // Not the default one, which works out a streaming format from every address of the queue (US-041 RN-12).
            ProgressiveMediaSource.Factory(dataSourceFactory).setLoadErrorHandlingPolicy(withoutRetries()),
        )
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        // Keeps the processor awake only while a track sounds or is being prepared (US-025 RN-01).
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()
}

/** By default a file that cannot be read is tried again for some seconds, and the next track would wait (RN-01). */
@OptIn(UnstableApi::class)
private fun withoutRetries(): LoadErrorHandlingPolicy =
    object : DefaultLoadErrorHandlingPolicy() {
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long = C.TIME_UNSET
    }
