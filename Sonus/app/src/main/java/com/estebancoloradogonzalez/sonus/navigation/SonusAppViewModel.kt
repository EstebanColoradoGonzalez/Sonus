package com.estebancoloradogonzalez.sonus.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CompleteOnboardingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.IsOnboardingCompletedUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * App-level coordinator of the first-run gating (US-004). On creation it resolves the start
 * destination by reading `AppSettings.onboardingCompleted` (Escenario 3/5) and exposes
 * [completeOnboarding] to close the flow on the SCAN → LIBRARY transition (`TRG-CFG-02`,
 * Escenario 1/4). Also holds the touches on the playback notification until the graph can attend them
 * (US-025). Holds no business rule nor I/O; delegates to the use cases.
 */
@HiltViewModel
class SonusAppViewModel
    @Inject
    constructor(
        private val isOnboardingCompleted: IsOnboardingCompletedUseCase,
        private val completeOnboardingUseCase: CompleteOnboardingUseCase,
        private val observeNowPlaying: ObserveNowPlayingUseCase,
    ) : ViewModel() {
        private val _startDestination = MutableStateFlow<StartDestinationUiState>(StartDestinationUiState.Loading)
        val startDestination: StateFlow<StartDestinationUiState> = _startDestination.asStateFlow()

        private val _playerRequests = Channel<Unit>(Channel.CONFLATED)

        /** Each touch on the playback notification, attended only once (US-025 RN-05). */
        val playerRequests: Flow<Unit> = _playerRequests.receiveAsFlow()

        private var isGraphRestored = false

        init {
            viewModelScope.launch {
                _startDestination.value =
                    if (isOnboardingCompleted()) {
                        StartDestinationUiState.Library
                    } else {
                        StartDestinationUiState.Onboarding
                    }
            }
        }

        fun requestPlayer() {
            _playerRequests.trySend(Unit)
        }

        suspend fun hasSession(): Boolean = observeNowPlaying().first().status != PlaybackStatus.IDLE

        /**
         * Whether the screens restored by the system must be left because their session is gone. Only the first time:
         * afterwards the Listener is the one who chooses where to be.
         */
        suspend fun hasLostSession(): Boolean {
            val isFirstTime = !isGraphRestored
            isGraphRestored = true
            return isFirstTime && !hasSession()
        }

        /**
         * Marks the onboarding as completed on the transition to the library. Fire-and-forget: the
         * result is intentionally ignored so a persistence failure degrades gracefully without
         * blocking the transition (Escenario 6); the operation is idempotent and retriable.
         */
        fun completeOnboarding() {
            viewModelScope.launch { completeOnboardingUseCase(SettingsCommand.CompleteOnboarding) }
        }
    }
