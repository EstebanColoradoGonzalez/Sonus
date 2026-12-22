package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.TogglePlayPauseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the full player screen (US-013 `TRG-OBS-01` + US-014 `TRG-PLAY-02`). Projects the real-time
 * [NowPlayingState] from the Playback Engine as immutable state and relays the Listener's play/pause
 * intention; holds no business rule nor I/O — observing and the toggle are delegated to use cases
 * (blueprint §3 C-01). The no-op guard and pause-time persistence live in the engine, not here.
 */
@HiltViewModel
class PlayerViewModel
    @Inject
    constructor(
        observeNowPlaying: ObserveNowPlayingUseCase,
        private val togglePlayPause: TogglePlayPauseUseCase,
    ) : ViewModel() {
        val uiState: StateFlow<NowPlayingState> =
            observeNowPlaying().stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = NowPlayingState.IDLE,
            )

        /** Relays the Listener's play/pause tap to the engine (`TRG-PLAY-02`, Escenario 1/2). */
        fun onTogglePlayPause() {
            viewModelScope.launch { togglePlayPause() }
        }

        companion object {
            private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        }
    }
