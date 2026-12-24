package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.limitPlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.model.normalizePlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CreatePlaylistUseCase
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
 * Drives the dialog that creates a playlist (US-032, `TRG-PLST-01`). What is written survives turning the screen, and
 * so does saving. Its notices are the ones of the library, where the dialog opens. It may also be open over the one
 * that adds a track to a playlist, to create it with that track (US-034 Scenario 3).
 */
@HiltViewModel
class CreatePlaylistViewModel
    @Inject
    constructor(
        private val createPlaylist: CreatePlaylistUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(CreatePlaylistUiState())
        val uiState: StateFlow<CreatePlaylistUiState> = _uiState.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        /** Nothing answers while saving, so each order creates one playlist (RN-05). */
        fun onCommand(command: CreatePlaylistCommand) {
            if (_uiState.value.isSaving) {
                return
            }
            when (command) {
                is CreatePlaylistCommand.Open ->
                    _uiState.update { CreatePlaylistUiState(isOpen = true, firstTrackId = command.firstTrackId) }
                is CreatePlaylistCommand.ChangeName -> changeName(limitPlaylistName(command.text))
                CreatePlaylistCommand.Create -> create()
                CreatePlaylistCommand.Cancel -> _uiState.update { CreatePlaylistUiState() }
            }
        }

        /** The field also tells when only its cursor moves, or when what is written does not fit: nothing changes. */
        private fun changeName(name: String) =
            _uiState.update { if (it.name == name) it else it.copy(name = name, hasFailed = false) }

        private fun create() {
            val state = _uiState.value
            if (!state.isOpen || !state.canCreate) {
                return
            }
            _uiState.update { it.copy(isSaving = true, hasFailed = false) }
            viewModelScope.launch {
                when (val result = createPlaylist(PlaylistCommand.Create(state.name, state.firstTrackId))) {
                    is OperationResult.Success -> close(state.createdEvent(result.data))
                    is OperationResult.Failure ->
                        if (result.error is DomainError.EntityNotFound) {
                            close(LibraryUiEvent.TrackMissing)
                        } else {
                            _uiState.update { it.copy(isSaving = false, hasFailed = true) }
                        }
                }
            }
        }

        /** With a track, only that it was added is told (US-034 Scenario 3). */
        private fun CreatePlaylistUiState.createdEvent(playlistId: PlaylistId): LibraryUiEvent {
            val savedName = normalizePlaylistName(name)
            return if (firstTrackId == null) {
                LibraryUiEvent.PlaylistCreated(PlaylistView(playlistId, savedName, trackCount = 0))
            } else {
                LibraryUiEvent.TrackAddedToPlaylist(savedName)
            }
        }

        private suspend fun close(event: LibraryUiEvent) {
            _uiState.update { CreatePlaylistUiState() }
            _events.send(event)
        }
    }
