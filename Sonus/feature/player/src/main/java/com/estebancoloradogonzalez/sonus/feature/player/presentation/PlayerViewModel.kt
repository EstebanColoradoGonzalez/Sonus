package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Drives the full player screen (US-013, `TRG-OBS-01`). Projects the real-time [NowPlayingState] from
 * the Playback Engine as immutable state; holds no business rule nor I/O — it only observes the engine
 * (blueprint §3 C-01). Transport commands (play/pause, next…) arrive in US-014+.
 */
@HiltViewModel
class PlayerViewModel
    @Inject
    constructor(
        observeNowPlaying: ObserveNowPlayingUseCase,
    ) : ViewModel() {
        val uiState: StateFlow<NowPlayingState> =
            observeNowPlaying().stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = NowPlayingState.IDLE,
            )

        companion object {
            private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        }
    }
