package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Context
import android.content.Intent
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service-host adapter for the domain [PlaybackController] port (blueprint §3 C-02, [RF-07]). Not a
 * data-layer repository (so it does not carry the `Impl` suffix, coding-standards §2.3): it is the
 * bridge that starts the [PlaybackService] — which hydrates and plays the already-persisted
 * session (`TRG-PLAY-01`) — and exposes the process-wide [NowPlayingBus] as the now-playing stream
 * (`TRG-OBS-01`).
 */
@Suppress("TooManyFunctions") // One function per operation of the port.
@Singleton
class ServicePlaybackController
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val nowPlayingBus: NowPlayingBus,
        private val queueRequests: QueueRequests,
        private val rejectedOrderBus: RejectedOrderBus,
        private val skipNoticeBus: SkipNoticeBus,
    ) : PlaybackController {
        override suspend fun prepareAndPlay(startShuffled: Boolean) =
            context.sendOrder(PlaybackService.ACTION_PLAY_CURRENT) {
                putExtra(PlaybackService.EXTRA_START_SHUFFLED, startShuffled)
            }

        /** Without a session there is nothing to save, and the order would start the service just for it. */
        override suspend fun saveListeningPoint() {
            if (nowPlayingBus.state.value.status != PlaybackStatus.IDLE) {
                queueRequests.request { requestId ->
                    context.sendOrder(PlaybackService.ACTION_SAVE_LISTENING_POINT) {
                        putExtra(PlaybackService.EXTRA_REQUEST_ID, requestId)
                    }
                }
            }
        }

        override suspend fun togglePlayPause() = context.sendOrder(PlaybackService.ACTION_TOGGLE_PLAY_PAUSE)

        override suspend fun skipToNext() = context.sendOrder(PlaybackService.ACTION_SKIP_TO_NEXT)

        override suspend fun skipToPrevious() = context.sendOrder(PlaybackService.ACTION_SKIP_TO_PREVIOUS)

        override suspend fun stop() = context.sendOrder(PlaybackService.ACTION_STOP)

        override suspend fun cycleRepeatMode() = context.sendOrder(PlaybackService.ACTION_CYCLE_REPEAT_MODE)

        override suspend fun toggleShuffle() = context.sendOrder(PlaybackService.ACTION_TOGGLE_SHUFFLE)

        override suspend fun seekTo(
            positionMs: Long,
            playthroughId: Long,
        ) = context.sendOrder(PlaybackService.ACTION_SEEK_TO) {
            putExtra(PlaybackService.EXTRA_POSITION_MS, positionMs)
            putExtra(PlaybackService.EXTRA_PLAYTHROUGH_ID, playthroughId)
        }

        override suspend fun enqueue(
            trackId: Long,
            mode: EnqueueMode,
        ): OperationResult<Unit> =
            queueRequests.request { requestId ->
                context.sendOrder(PlaybackService.ACTION_ENQUEUE) {
                    putExtra(PlaybackService.EXTRA_TRACK_ID, trackId)
                    putExtra(PlaybackService.EXTRA_ENQUEUE_MODE, mode.name)
                    putExtra(PlaybackService.EXTRA_REQUEST_ID, requestId)
                }
            }

        override suspend fun removeFromQueue(queueItemId: Long): OperationResult<Unit> =
            queueRequests.request { requestId ->
                context.sendOrder(PlaybackService.ACTION_REMOVE_FROM_QUEUE) {
                    putExtra(PlaybackService.EXTRA_QUEUE_ITEM_ID, queueItemId)
                    putExtra(PlaybackService.EXTRA_REQUEST_ID, requestId)
                }
            }

        override suspend fun reorderQueue(
            orderedQueueItemIds: List<Long>,
            movedQueueItemId: Long,
        ): OperationResult<Unit> =
            queueRequests.request { requestId ->
                context.sendOrder(PlaybackService.ACTION_REORDER_QUEUE) {
                    putExtra(PlaybackService.EXTRA_ORDERED_QUEUE_ITEM_IDS, orderedQueueItemIds.toLongArray())
                    putExtra(PlaybackService.EXTRA_QUEUE_ITEM_ID, movedQueueItemId)
                    putExtra(PlaybackService.EXTRA_REQUEST_ID, requestId)
                }
            }

        override fun observeNowPlaying(): Flow<NowPlayingState> = nowPlayingBus.state

        override fun observeRejectedOrders(): Flow<Unit> = rejectedOrderBus.orders

        override fun observeSkipNotices(): Flow<SkipNotice> = skipNoticeBus.notices
    }

/**
 * Uses a plain start: an order may end the queue, find no track to play or do nothing, and then the service never
 * becomes foreground, which `startForegroundService` would punish by closing the app. It is allowed because the order
 * only comes from a visible screen; Media3 promotes the service when it plays.
 */
private fun Context.sendOrder(
    orderAction: String,
    configure: Intent.() -> Unit = {},
) {
    val intent = Intent(this, PlaybackService::class.java).apply { action = orderAction }
    startService(intent.apply(configure))
}
