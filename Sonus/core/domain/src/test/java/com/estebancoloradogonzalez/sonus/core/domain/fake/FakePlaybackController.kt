package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory [PlaybackController] that counts `prepareAndPlay` calls and emits a fixed now-playing
 * stream (fakes over mocks for ports — coding-standards §5.3).
 */
class FakePlaybackController : PlaybackController {
    var prepareAndPlayCallCount: Int = 0
    var togglePlayPauseCallCount: Int = 0
    var skipToNextCallCount: Int = 0
    var skipToPreviousCallCount: Int = 0

    override suspend fun prepareAndPlay() {
        prepareAndPlayCallCount++
    }

    override suspend fun togglePlayPause() {
        togglePlayPauseCallCount++
    }

    override suspend fun skipToNext() {
        skipToNextCallCount++
    }

    override suspend fun skipToPrevious() {
        skipToPreviousCallCount++
    }

    override fun observeNowPlaying(): Flow<NowPlayingState> = flowOf(NowPlayingState.IDLE)
}
