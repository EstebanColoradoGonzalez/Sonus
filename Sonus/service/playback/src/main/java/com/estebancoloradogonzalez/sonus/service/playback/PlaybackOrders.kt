package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Intent
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_CYCLE_REPEAT_MODE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_ENQUEUE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_PLAY_CURRENT
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_REMOVE_FROM_QUEUE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_REORDER_QUEUE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_RESTORE_SESSION
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_SAVE_LISTENING_POINT
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_SEEK_TO
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_SKIP_TO_NEXT
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_SKIP_TO_PREVIOUS
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_STOP
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_TOGGLE_PLAY_PAUSE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.ACTION_TOGGLE_SHUFFLE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_ENQUEUE_MODE
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_ORDERED_QUEUE_ITEM_IDS
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_PLAYTHROUGH_ID
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_POSITION_MS
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_QUEUE_ITEM_ID
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_REQUEST_ID
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_START_SHUFFLED
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackService.Companion.EXTRA_TRACK_ID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Translates the intents of [ServicePlaybackController] into orders for the engine. Main thread only. */
internal class PlaybackOrders(
    private val sonusPlayer: SonusPlayer,
    private val queueRequests: QueueRequests,
    private val scope: CoroutineScope,
    private val onStop: (startId: Int) -> Unit,
    private val onSessionRestored: () -> Unit,
) {
    /** Does what [intent] asks; [startId] lets an order that finds no session close the service it started. */
    fun follow(
        intent: Intent,
        startId: Int,
    ) {
        when (intent.action) {
            ACTION_PLAY_CURRENT -> {
                val startShuffled = intent.getBooleanExtra(EXTRA_START_SHUFFLED, false)
                scope.launch { sonusPlayer.prepareAndPlayCurrentSession(startShuffled) }
            }
            ACTION_RESTORE_SESSION -> changeQueue(intent, startId, ::restoreSession)
            ACTION_TOGGLE_PLAY_PAUSE -> sonusPlayer.togglePlayPause()
            ACTION_SKIP_TO_NEXT -> sonusPlayer.skipToNext()
            ACTION_SKIP_TO_PREVIOUS -> sonusPlayer.skipToPrevious()
            ACTION_STOP -> sonusPlayer.stop()
            ACTION_CYCLE_REPEAT_MODE -> sonusPlayer.cycleRepeatMode()
            ACTION_TOGGLE_SHUFFLE -> sonusPlayer.toggleShuffle()
            ACTION_SAVE_LISTENING_POINT -> changeQueue(intent, startId) { it.saveListeningPoint() }
            ACTION_ENQUEUE -> enqueue(intent, startId)
            ACTION_REMOVE_FROM_QUEUE -> {
                val command = PlayerCommand.RemoveFromQueue(intent.getLongExtra(EXTRA_QUEUE_ITEM_ID, 0L))
                changeQueue(intent, startId) { it.removeFromQueue(command) }
            }
            ACTION_REORDER_QUEUE -> reorderQueue(intent, startId)
            ACTION_SEEK_TO ->
                sonusPlayer.seekTo(
                    positionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L),
                    playthroughId = intent.getLongExtra(EXTRA_PLAYTHROUGH_ID, 0L),
                )
        }
    }

    private suspend fun restoreSession(player: SonusPlayer): OperationResult<Unit> =
        player.restoreSession().also { result ->
            when (result) {
                is OperationResult.Success -> onSessionRestored()
                is OperationResult.Failure -> Unit
            }
        }

    private fun enqueue(
        intent: Intent,
        startId: Int,
    ) {
        val mode = EnqueueMode.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_ENQUEUE_MODE) } ?: return
        val command = PlayerCommand.Enqueue(intent.getLongExtra(EXTRA_TRACK_ID, 0L), mode)
        changeQueue(intent, startId) { it.enqueue(command) }
    }

    private fun reorderQueue(
        intent: Intent,
        startId: Int,
    ) {
        val command =
            PlayerCommand.ReorderQueue(
                orderedQueueItemIds = intent.getLongArrayExtra(EXTRA_ORDERED_QUEUE_ITEM_IDS)?.toList().orEmpty(),
                movedQueueItemId = intent.getLongExtra(EXTRA_QUEUE_ITEM_ID, 0L),
            )
        changeQueue(intent, startId) { it.reorderQueue(command) }
    }

    /**
     * Runs [change], or what must precede it, and answers its request. An order without a session may have started the
     * service just for it.
     */
    private fun changeQueue(
        intent: Intent,
        startId: Int,
        change: suspend (SonusPlayer) -> OperationResult<Unit>,
    ) {
        scope.launch {
            val result = change(sonusPlayer)
            queueRequests.complete(intent.getLongExtra(EXTRA_REQUEST_ID, 0L), result)
            if (result == OperationResult.Failure(DomainError.NoActiveSession)) {
                onStop(startId)
            }
        }
    }
}
