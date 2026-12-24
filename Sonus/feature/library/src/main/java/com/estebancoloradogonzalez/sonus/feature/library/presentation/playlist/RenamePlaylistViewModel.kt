package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.limitPlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.model.normalizePlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RenamePlaylistUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the dialog that renames a playlist (US-033, `TRG-PLST-02`). What is written survives turning the screen, and
 * so does saving. Its notices are the ones of the library, where the dialog opens.
 */
@HiltViewModel
class RenamePlaylistViewModel
    @Inject
    constructor(
        private val renamePlaylist: RenamePlaylistUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(RenamePlaylistUiState())
        val uiState: StateFlow<RenamePlaylistUiState> = _uiState.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        /** Nothing answers while saving, so each order renames once (RN-04). */
        fun onCommand(command: RenamePlaylistCommand) {
            if (_uiState.value.isSaving) {
                return
            }
            when (command) {
                is RenamePlaylistCommand.Open ->
                    _uiState.update { RenamePlaylistUiState(playlist = command.playlist, name = command.playlist.name) }
                is RenamePlaylistCommand.ChangeName -> changeName(limitPlaylistName(command.text))
                RenamePlaylistCommand.Rename -> rename()
                RenamePlaylistCommand.Cancel -> _uiState.update { RenamePlaylistUiState() }
            }
        }

        /** The field also tells when only its cursor moves, or when what is written does not fit: nothing changes. */
        private fun changeName(name: String) =
            _uiState.update { if (it.name == name) it else it.copy(name = name, hasFailed = false) }

        private fun rename() {
            val state = _uiState.value
            val playlist = state.playlist
            if (playlist == null || !state.canRename) {
                return
            }
            _uiState.update { it.copy(isSaving = true, hasFailed = false) }
            viewModelScope.launch {
                when (renamePlaylist(PlaylistCommand.Rename(playlist.id, state.name))) {
                    is OperationResult.Success -> {
                        _uiState.update { RenamePlaylistUiState() }
                        val renamed = playlist.copy(name = normalizePlaylistName(state.name))
                        _events.send(LibraryUiEvent.PlaylistRenamed(renamed))
                    }
                    is OperationResult.Failure -> _uiState.update { it.copy(isSaving = false, hasFailed = true) }
                }
            }
        }
    }
