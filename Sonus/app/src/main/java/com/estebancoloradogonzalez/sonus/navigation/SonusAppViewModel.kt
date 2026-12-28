package com.estebancoloradogonzalez.sonus.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CompleteOnboardingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DiscardArtworkDraftUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.IsOnboardingCompletedUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveThemeUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RestoreSessionUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.UpdateLibraryWhileVisibleUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.WritePendingTypesWhileVisibleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * App-level coordinator of the first-run gating (US-004). On creation it resolves the start destination by reading
 * `AppSettings.onboardingCompleted` (Scenario 3/5) and exposes [completeOnboarding] to close the flow on the SCAN →
 * LIBRARY transition (`TRG-CFG-02`, Scenario 1/4). Also holds the touches on the playback notification until the graph
 * can attend them (US-025), asks for the saved session each time the app is shown (US-030), tells the chosen theme
 * (US-039), keeps the library up to date while the app is on screen (US-044), and has the pending types written when it
 * is shown (US-046). Holds no business rule nor I/O; delegates to the use cases.
 */
@HiltViewModel
@Suppress("LongParameterList") // One use case for each thing that depends on the app being shown.
class SonusAppViewModel
    @Inject
    constructor(
        private val isOnboardingCompleted: IsOnboardingCompletedUseCase,
        private val completeOnboardingUseCase: CompleteOnboardingUseCase,
        private val restoreSession: RestoreSessionUseCase,
        private val discardArtworkDraft: DiscardArtworkDraftUseCase,
        private val updateLibraryWhileVisible: UpdateLibraryWhileVisibleUseCase,
        private val writePendingTypesWhileVisible: WritePendingTypesWhileVisibleUseCase,
        observeTheme: ObserveThemeUseCase,
    ) : ViewModel() {
        private val _startDestination = MutableStateFlow<StartDestinationUiState>(StartDestinationUiState.Loading)
        val startDestination: StateFlow<StartDestinationUiState> = _startDestination.asStateFlow()

        private val _theme = MutableStateFlow<ThemePreference?>(null)

        /** The chosen theme, or null until it is known: nothing must be drawn before (US-039 RN-06). */
        val theme: StateFlow<ThemePreference?> = _theme.asStateFlow()

        private val _playerRequests = Channel<Unit>(Channel.CONFLATED)

        /** Each touch on the playback notification, attended only once (US-025 RN-05). */
        val playerRequests: Flow<Unit> = _playerRequests.receiveAsFlow()

        private val _lostSessions = Channel<Unit>(Channel.CONFLATED)

        /** Each time the app is shown without a session to restore: its screens make no sense (US-030 Scenario 7). */
        val lostSessions: Flow<Unit> = _lostSessions.receiveAsFlow()

        init {
            viewModelScope.launch { observeTheme().collect { _theme.value = it } }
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

        /** The app starts from the library: the image chosen in a form that is gone is of no use (US-043 RN-14). */
        fun onOpenedAnew() {
            viewModelScope.launch { discardArtworkDraft() }
        }

        /** The app is shown again: the saved session is restored unless one is loaded (US-030 RN-05). */
        fun onVisible() {
            writePendingTypesWhileVisible(isVisible = true)
            updateLibraryWhileVisible(isVisible = true)
            viewModelScope.launch {
                if (!hasSession()) {
                    _lostSessions.trySend(Unit)
                }
            }
        }

        /** The app is no longer on screen. */
        fun onHidden() {
            writePendingTypesWhileVisible(isVisible = false)
            updateLibraryWhileVisible(isVisible = false)
        }

        /** Whether there is a session, waiting for the one that is being restored. */
        suspend fun hasSession(): Boolean =
            when (restoreSession()) {
                is OperationResult.Success -> true
                is OperationResult.Failure -> false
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
