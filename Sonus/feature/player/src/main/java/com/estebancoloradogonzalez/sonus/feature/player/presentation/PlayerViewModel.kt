package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveRejectedOrdersUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveSkipNoticesUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SeekToUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

/**
 * Drives the full player screen (US-013 `TRG-OBS-01` + US-014 `TRG-PLAY-02` + US-015
 * `TRG-PLAY-03`/`04` + US-016 `TRG-PLAY-05` + US-017 `TRG-PLAY-06` + US-018 `TRG-PLAY-07` + US-019
 * `TRG-PLAY-08`). Projects the real-time [NowPlayingState] from the Playback Engine as immutable state and relays
 * the Listener's transport intentions; holds no business rule nor I/O — both are delegated to use cases
 * (blueprint §3 C-01). The no-op guard and the session persistence live in the engine, not here. The seek in
 * progress is transient UI state: the engine only hears about it when the Listener releases the bar.
 */
@HiltViewModel
class PlayerViewModel
    @Inject
    constructor(
        observeNowPlaying: ObserveNowPlayingUseCase,
        observeRejectedOrders: ObserveRejectedOrdersUseCase,
        observeSkipNotices: ObserveSkipNoticesUseCase,
        private val transport: TransportUseCases,
        private val seekTo: SeekToUseCase,
    ) : ViewModel() {
        private val pendingSeek = MutableStateFlow<PendingSeek?>(null)

        /** Until the engine tells its state, whether there is a session is not known (US-030 RN-09). */
        val uiState: StateFlow<NowPlayingState> =
            observeNowPlaying()
                .onEach { state -> pendingSeek.update { it?.settledBy(state) } }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                    initialValue = NowPlayingState.IDLE.copy(isRestoring = true),
                )

        /** Progress bar, or `null` when it must be hidden (US-016 Scenario 11). */
        val seekBar: StateFlow<SeekBarUiState?> =
            combine(uiState, pendingSeek) { state, pending -> state.toSeekBarUiState(pending?.targetMs) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                    initialValue = null,
                )

        /** Each order that could not sound because another app has the audio (US-027 RN-07). */
        val rejectedOrders: Flow<Unit> = observeRejectedOrders()

        /** Which tracks were passed over because they cannot be played (US-029 RN-06). */
        val skipNotices: Flow<SkipNotice> = observeSkipNotices()

        /** Relays the Listener's play/pause tap to the engine (`TRG-PLAY-02`, Escenario 1/2). */
        fun onTogglePlayPause() {
            viewModelScope.launch { transport.togglePlayPause() }
        }

        /** Relays the Listener's "next" tap to the engine (`TRG-PLAY-03`). */
        fun onSkipToNext() {
            viewModelScope.launch { transport.skipToNext() }
        }

        /** Relays the Listener's "previous" tap to the engine (`TRG-PLAY-04`). */
        fun onSkipToPrevious() {
            viewModelScope.launch { transport.skipToPrevious() }
        }

        /** Relays the Listener's "stop" tap to the engine (`TRG-PLAY-06`). */
        fun onStop() {
            viewModelScope.launch { transport.stopPlayback() }
        }

        /** Relays the Listener's "repeat" tap to the engine (`TRG-PLAY-07`), which resolves the next mode. */
        fun onCycleRepeatMode() {
            viewModelScope.launch { transport.cycleRepeatMode() }
        }

        /** Relays the Listener's "shuffle" tap to the engine (`TRG-PLAY-08`), which resolves the new state. */
        fun onToggleShuffle() {
            viewModelScope.launch { transport.toggleShuffle() }
        }

        /** The Listener touched the bar at [positionMs]; ignored while it is not available. */
        fun onSeekStart(positionMs: Long) {
            val state = uiState.value
            if (state.toSeekBarUiState()?.isEnabled == true) {
                pendingSeek.value = PendingSeek(positionMs, state.playthroughId)
            }
        }

        /** The finger moved to [positionMs]; ignored once the gesture was cancelled. */
        fun onSeekMove(positionMs: Long) {
            pendingSeek.update { pending -> pending?.takeUnless { it.isReleased }?.copy(targetMs = positionMs) }
        }

        /** Relays the seek to the engine (`TRG-PLAY-05`) unless the gesture was cancelled. */
        fun onSeekRelease() {
            val released = pendingSeek.value?.takeUnless { it.isReleased }?.copy(isReleased = true) ?: return
            pendingSeek.value = released
            viewModelScope.launch {
                seekTo(PlayerCommand.SeekTo(released.targetMs, released.playthroughId))
                // The engine may drop the order; the bar must not keep showing a position never reached.
                delay(SEEK_SETTLE_TIMEOUT_MS)
                pendingSeek.update { pending -> pending.takeUnless { it === released } }
            }
        }

        /** The gesture ended without releasing the bar (US-016 RN-08). */
        fun onSeekCancel() {
            pendingSeek.update { pending -> pending?.takeIf { it.isReleased } }
        }

        private data class PendingSeek(
            val targetMs: Long,
            val playthroughId: Long,
            val isReleased: Boolean = false,
        ) {
            /**
             * This seek, or `null` when the track changed, restarted or no longer admits it (US-016 Scenario 12),
             * or when it was released and the engine already reached it.
             */
            fun settledBy(state: NowPlayingState): PendingSeek? {
                val isReached = abs(state.positionMs - targetMs) <= SEEK_REACHED_TOLERANCE_MS
                return takeIf {
                    playthroughId == state.playthroughId &&
                        state.toSeekBarUiState()?.isEnabled == true &&
                        !(isReleased && isReached)
                }
            }
        }

        companion object {
            private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
            private const val SEEK_SETTLE_TIMEOUT_MS = 1_000L
            private const val SEEK_REACHED_TOLERANCE_MS = 1_000L
        }
    }
