package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveQueueUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RemoveFromQueueUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the queue screen (US-021): the saved queue in the order it plays, with the current track of the engine, and
 * removing a place from it (`TRG-QUEUE-02`). Without a session there is no queue to show, even if one was saved.
 */
@HiltViewModel
class QueueViewModel
    @Inject
    constructor(
        observeQueue: ObserveQueueUseCase,
        observeNowPlaying: ObserveNowPlayingUseCase,
        private val removeFromQueue: RemoveFromQueueUseCase,
    ) : ViewModel() {
        val uiState: StateFlow<QueueUiState> =
            combine(
                observeQueue(),
                // The position changes all the time, and the list does not depend on it.
                observeNowPlaying().map { it.status.hasSession() to it.currentQueueItemId }.distinctUntilChanged(),
            ) { tracks, (hasSession, currentQueueItemId) ->
                if (hasSession) QueueUiState(tracks, currentQueueItemId) else QueueUiState(emptyList())
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = QueueUiState(),
            )

        private val _events = Channel<QueueUiEvent>(Channel.BUFFERED)
        val events: Flow<QueueUiEvent> = _events.receiveAsFlow()

        private var repeatedTapWindow: Job? = null

        /**
         * Removes the place [queueItemId] and tells it. Ignored right after another tap, which would remove the track
         * that has just taken the place of the previous one (RN-10). Nothing is told when it had already left.
         */
        fun onRemove(queueItemId: Long) {
            if (repeatedTapWindow?.isActive == true) {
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

        companion object {
            private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
            private const val REPEATED_TAP_WINDOW_MS = 300L
        }
    }
