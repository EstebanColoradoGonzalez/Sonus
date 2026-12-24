package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveQueueUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RemoveFromQueueUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ReorderQueueUseCase
import com.estebancoloradogonzalez.sonus.core.ui.drag.DragActions
import com.estebancoloradogonzalez.sonus.core.ui.drag.ListDrag
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Drives the queue screen (US-021): the saved queue in the order it plays, with the current track of the engine, and
 * removing a place from it (`TRG-QUEUE-02`) or moving it (`TRG-QUEUE-03`, US-022). Without a session there is no queue
 * to show; while the saved one is being restored, it is not known yet (US-030 RN-09).
 */
@HiltViewModel
class QueueViewModel
    @Inject
    constructor(
        observeQueue: ObserveQueueUseCase,
        observeNowPlaying: ObserveNowPlayingUseCase,
        private val removeFromQueue: RemoveFromQueueUseCase,
        private val reorderQueue: ReorderQueueUseCase,
    ) : ViewModel(), DragActions {
        /** The move in progress, from picking the track up until its new place is saved. */
        private val drag = MutableStateFlow<ListDrag?>(null)

        val uiState: StateFlow<QueueUiState> =
            combine(
                observeQueue(),
                // The position changes all the time, and the list does not depend on it.
                observeNowPlaying().map { it.toQueueSession() }.distinctUntilChanged(),
                drag,
            ) { tracks, session, move ->
                val hasSession = session.isLoaded
                val validMove = move?.takeIf { hasSession && it.initialIds == tracks.map(QueueTrackView::queueItemId) }
                if (validMove == null) {
                    // The queue is another one: what was being moved no longer applies (US-022 Scenario 11).
                    drag.compareAndSet(move, null)
                }
                when {
                    session.isRestoring -> QueueUiState()
                    hasSession ->
                        QueueUiState(
                            tracks = validMove?.arrange(tracks, QueueTrackView::queueItemId) ?: tracks,
                            currentQueueItemId = session.currentQueueItemId,
                            draggedQueueItemId = validMove?.takeIf { !it.isDropped }?.itemId,
                        )
                    else -> QueueUiState(emptyList())
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = QueueUiState(),
            )

        private val _events = Channel<QueueUiEvent>(Channel.BUFFERED)
        val events: Flow<QueueUiEvent> = _events.receiveAsFlow()

        private var repeatedTapWindow: Job? = null

        /** The moves are saved one by one: each one starts from the list the previous one left. */
        private val moveLock = Mutex()

        /**
         * Removes the place [queueItemId] and tells it. Ignored right after another tap, which would remove the track
         * that has just taken the place of the previous one (RN-10). Nothing is told when it had already left.
         * Ignored too while a track is dragged (US-022 RN-10).
         */
        fun onRemove(queueItemId: Long) {
            if (repeatedTapWindow?.isActive == true || uiState.value.draggedQueueItemId != null) {
                return
            }
            repeatedTapWindow = viewModelScope.launch { delay(REPEATED_TAP_WINDOW_MS) }
            viewModelScope.launch {
                when (removeFromQueue(PlayerCommand.RemoveFromQueue(queueItemId))) {
                    is OperationResult.Success -> _events.send(QueueUiEvent.TrackRemoved)
                    is OperationResult.Failure -> Unit
                }
            }
        }

        /** Picks up the track at [itemId]; ignored while another move is in progress (US-022 RN-10). */
        override fun onDragStart(itemId: Long) {
            moveOf(itemId)?.let { drag.compareAndSet(null, it) }
        }

        /** The dragged track is over [place] of the list. Nothing changes in the queue yet (US-022 RN-09). */
        override fun onDragMove(place: Int) {
            drag.update { move ->
                if (move == null || move.isDropped) move else move.movedTo(place)
            }
        }

        /** Leaves the dragged track where it is now; nothing is requested when it is where it started. */
        override fun onDrop() {
            val move = drag.value?.takeIf { !it.isDropped } ?: return
            if (move.orderedIds == move.initialIds) {
                drag.value = null
                return
            }
            drag.value = move.copy(isDropped = true)
            viewModelScope.launch { moveLock.withLock { save(move) } }
        }

        /** The drag was interrupted: the track goes back to its place. */
        override fun onDragCancel() {
            drag.update { move -> move?.takeIf { it.isDropped } }
        }

        /** Moves the track at [itemId] by [step] places without dragging it, and tells its new place. */
        override fun onMove(
            itemId: Long,
            step: Int,
        ) {
            viewModelScope.launch {
                moveLock.withLock {
                    val start = moveOf(itemId) ?: return@withLock
                    val move = start.copy(place = start.place + step, isDropped = true)
                    if (move.place in move.initialIds.indices && drag.compareAndSet(null, move) && save(move)) {
                        _events.send(QueueUiEvent.TrackMoved(move.place + 1, move.initialIds.size))
                    }
                }
            }
        }

        /** The track at [itemId] just picked up from the list, or `null` when it is not in it. */
        private fun moveOf(itemId: Long): ListDrag? =
            ListDrag.of(itemId, uiState.value.tracks.orEmpty().map { it.queueItemId })

        /**
         * Requests [move], showing its result until the saved queue arrives, so the track does not go back for a
         * moment. Returns whether it was applied: if the queue had changed, the list just shows the current one.
         */
        private suspend fun save(move: ListDrag): Boolean {
            val dropped = move.copy(isDropped = true)
            val isApplied =
                when (reorderQueue(PlayerCommand.ReorderQueue(move.orderedIds, move.itemId))) {
                    is OperationResult.Success -> true
                    is OperationResult.Failure -> false
                }
            if (isApplied) {
                withTimeoutOrNull(SAVED_QUEUE_TIMEOUT_MS) { drag.first { it != dropped } }
            }
            drag.compareAndSet(dropped, null)
            return isApplied
        }

        private fun NowPlayingState.toQueueSession() =
            QueueSession(status.hasSession(), isRestoring, currentQueueItemId)

        /** What the list needs to know about the session. */
        private data class QueueSession(
            val isLoaded: Boolean,
            val isRestoring: Boolean,
            val currentQueueItemId: Long?,
        )

        companion object {
            private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
            private const val REPEATED_TAP_WINDOW_MS = 300L
            private const val SAVED_QUEUE_TIMEOUT_MS = 500L
        }
    }
