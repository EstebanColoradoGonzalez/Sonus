package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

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

    /** Every track added, in order. */
    var enqueued: List<PlayerCommand.Enqueue> = emptyList()
        private set

    /** What adding a track answers. */
    var enqueueResult: OperationResult<Unit> = OperationResult.Success(Unit)

    /** Every place removed, in order. */
    var removed: List<Long> = emptyList()
        private set

    /** What removing a place answers. */
    var removeResult: OperationResult<Unit> = OperationResult.Success(Unit)

    /** Every place moved, in order. */
    var reordered: List<PlayerCommand.ReorderQueue> = emptyList()
        private set

    /** What moving a place answers. */
    var reorderResult: OperationResult<Unit> = OperationResult.Success(Unit)

    var saveListeningPointCallCount: Int = 0

    /** What the engine does when it is asked to save the listening point. */
    var onSaveListeningPoint: suspend () -> Unit = {}

    /** Every order rejected by the system. */
    var rejectedOrders: Flow<Unit> = emptyFlow()

    /** What the engine tells about the tracks passed over. */
    var skipNotices: Flow<SkipNotice> = emptyFlow()

    /** What restoring the session answers. */
    var restoreResult: OperationResult<Unit> = OperationResult.Success(Unit)

    /** What the engine is doing. */
    val nowPlaying = MutableStateFlow(NowPlayingState.IDLE)

    override suspend fun restoreSession(): OperationResult<Unit> = restoreResult

    override suspend fun saveListeningPoint() {
        saveListeningPointCallCount++
        onSaveListeningPoint()
    }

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

    override suspend fun enqueue(
        trackId: Long,
        mode: EnqueueMode,
    ): OperationResult<Unit> {
        enqueued += PlayerCommand.Enqueue(trackId, mode)
        return enqueueResult
    }

    override suspend fun removeFromQueue(queueItemId: Long): OperationResult<Unit> {
        removed += queueItemId
        return removeResult
    }

    override suspend fun reorderQueue(
        orderedQueueItemIds: List<Long>,
        movedQueueItemId: Long,
    ): OperationResult<Unit> {
        reordered += PlayerCommand.ReorderQueue(orderedQueueItemIds, movedQueueItemId)
        return reorderResult
    }

    override fun observeNowPlaying(): Flow<NowPlayingState> = nowPlaying

    override fun observeRejectedOrders(): Flow<Unit> = rejectedOrders

    override fun observeSkipNotices(): Flow<SkipNotice> = skipNotices
}
