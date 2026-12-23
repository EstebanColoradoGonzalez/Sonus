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
    var stopCallCount: Int = 0
    var cycleRepeatModeCallCount: Int = 0
    var toggleShuffleCallCount: Int = 0

    /** Whether the last `prepareAndPlay` asked for shuffle. */
    var startShuffled: Boolean? = null
        private set

    /** Every seek, as `positionMs to playthroughId`. */
    var seeks: List<Pair<Long, Long>> = emptyList()
        private set

    override suspend fun prepareAndPlay(startShuffled: Boolean) {
        prepareAndPlayCallCount++
        this.startShuffled = startShuffled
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

    override suspend fun seekTo(
        positionMs: Long,
        playthroughId: Long,
    ) {
        seeks += positionMs to playthroughId
    }

    override suspend fun stop() {
        stopCallCount++
    }

    override suspend fun cycleRepeatMode() {
        cycleRepeatModeCallCount++
    }

    override suspend fun toggleShuffle() {
        toggleShuffleCallCount++
    }

    override fun observeNowPlaying(): Flow<NowPlayingState> = flowOf(NowPlayingState.IDLE)
}
