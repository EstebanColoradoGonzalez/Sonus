package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveThemeUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SetThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Drives the settings (US-039). The chosen option always comes from what is saved, so it only changes once the save
 * succeeds and there is nothing to undo when it fails (RN-04).
 */
@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        observeTheme: ObserveThemeUseCase,
        private val setTheme: SetThemeUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SettingsUiState())
        val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

        private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
        val events: Flow<SettingsEvent> = _events.receiveAsFlow()

        private val saveTurn = Mutex()

        init {
            viewModelScope.launch {
                observeTheme().collect { theme -> _uiState.update { it.copy(theme = theme) } }
            }
        }

        /** Saves the touches one by one and in order, even once the screen is closed: the last one stays (RN-05). */
        fun onThemeSelected(theme: ThemePreference) {
            viewModelScope.launch {
                withContext(NonCancellable) {
                    saveTurn.withLock { save(theme) }
                }
            }
        }

        private suspend fun save(theme: ThemePreference) {
            when (setTheme(SettingsCommand.SetTheme(theme))) {
                is OperationResult.Success -> Unit
                is OperationResult.Failure -> _events.trySend(SettingsEvent.NotifyThemeNotSaved)
            }
        }
    }
