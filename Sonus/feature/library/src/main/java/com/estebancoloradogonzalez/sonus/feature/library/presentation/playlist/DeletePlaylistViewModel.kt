package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DeletePlaylistUseCase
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
 * Drives the dialog that confirms deleting a playlist (US-037, `TRG-PLST-06`). It survives turning the screen, and so
 * does deleting. Its notice is one of the library, where the dialog opens.
 */
@HiltViewModel
class DeletePlaylistViewModel
    @Inject
    constructor(
        private val deletePlaylist: DeletePlaylistUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DeletePlaylistUiState())
        val uiState: StateFlow<DeletePlaylistUiState> = _uiState.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        /** Nothing answers while deleting, so each confirmation deletes once and stays on screen (RN-03). */
        fun onCommand(command: DeletePlaylistCommand) {
            if (_uiState.value.isDeleting) {
                return
            }
            when (command) {
                is DeletePlaylistCommand.Open -> _uiState.update { DeletePlaylistUiState(playlist = command.playlist) }
                DeletePlaylistCommand.Delete -> delete()
                DeletePlaylistCommand.Cancel -> close()
            }
        }

        private fun close() = _uiState.update { DeletePlaylistUiState() }

        private fun delete() {
            val playlist = _uiState.value.playlist ?: return
            _uiState.update { it.copy(isDeleting = true, hasFailed = false) }
            viewModelScope.launch {
                when (val result = deletePlaylist(PlaylistCommand.Delete(playlist.id))) {
                    is OperationResult.Success -> {
                        close()
                        _events.send(LibraryUiEvent.PlaylistDeleted)
                    }
                    is OperationResult.Failure -> onFailure(result.error)
                }
            }
        }

        /** A playlist that no longer exists needs no deleting, so nothing is told (RN-06). */
        private fun onFailure(error: DomainError) {
            if (error is DomainError.EntityNotFound) {
                close()
            } else {
                _uiState.update { it.copy(isDeleting = false, hasFailed = true) }
            }
        }
    }
