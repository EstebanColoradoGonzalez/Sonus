package com.estebancoloradogonzalez.sonus.feature.library.presentation.delete

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.LibraryCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CountPlaylistsWithTrackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DeleteFileUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.GetTrackFileNameUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
 * Drives the dialog that confirms deleting the file of a track (US-038, `TRG-FILE-01`). It survives turning the screen,
 * and so does deleting. Its notices are ones of the library, where the dialog opens.
 */
@HiltViewModel
class DeleteFileViewModel
    @Inject
    constructor(
        private val deleteFile: DeleteFileUseCase,
        private val countPlaylists: CountPlaylistsWithTrackUseCase,
        private val getFileName: GetTrackFileNameUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DeleteFileUiState())
        val uiState: StateFlow<DeleteFileUiState> = _uiState.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        private var opening: Job? = null

        /** Nothing answers while deleting, so each confirmation deletes once and stays on screen (RN-04). */
        fun onCommand(command: DeleteFileCommand) {
            if (_uiState.value.isDeleting) {
                return
            }
            when (command) {
                is DeleteFileCommand.Open -> open(command.track)
                DeleteFileCommand.Delete -> delete()
                DeleteFileCommand.Cancel -> close()
            }
        }

        /** The storage may take long to tell the name of the file, so the dialog does not wait for it. */
        private fun open(track: TrackView) {
            opening?.cancel()
            opening =
                viewModelScope.launch {
                    when (val count = countPlaylists(track.id)) {
                        is OperationResult.Success -> {
                            _uiState.update { DeleteFileUiState(track = track, playlistCount = count.data) }
                            showFileName(track)
                        }
                        is OperationResult.Failure -> _events.send(LibraryUiEvent.FileNotDeleted)
                    }
                }
        }

        private suspend fun showFileName(track: TrackView) {
            when (val name = getFileName(track.id)) {
                is OperationResult.Success -> _uiState.update { it.copy(fileName = name.data) }
                // Without its name the file can still be deleted.
                is OperationResult.Failure -> Unit
            }
        }

        private fun close() {
            opening?.cancel()
            _uiState.update { DeleteFileUiState() }
        }

        private fun delete() {
            val track = _uiState.value.track ?: return
            _uiState.update { it.copy(isDeleting = true, error = null) }
            viewModelScope.launch {
                when (val result = deleteFile(LibraryCommand.DeleteFile(track.id, confirmed = true))) {
                    is OperationResult.Success -> closeTelling(LibraryUiEvent.FileDeleted)
                    is OperationResult.Failure -> onFailure(result.error)
                }
            }
        }

        /** Without the file or the track there is nothing left to delete (Scenario 9, RN-08). */
        private suspend fun onFailure(error: DomainError) {
            if (error is DomainError.EntityNotFound || error == DomainError.FileUnavailable) {
                closeTelling(LibraryUiEvent.TrackMissing)
            } else {
                _uiState.update { it.copy(isDeleting = false, error = error) }
            }
        }

        private suspend fun closeTelling(notice: LibraryUiEvent) {
            close()
            _events.send(notice)
        }
    }
