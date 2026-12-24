package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.EditTrackTagsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LoadEditableTrackUseCase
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
 * Drives the form that corrects a track (US-031, `TRG-META-01`). What is written survives turning the screen, and so
 * does saving. Holds no business rule nor I/O: both belong to the domain.
 */
@HiltViewModel
class EditTrackViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val loadEditableTrack: LoadEditableTrackUseCase,
        private val editTrackTags: EditTrackTagsUseCase,
    ) : ViewModel() {
        private val trackId: TrackId = checkNotNull(savedStateHandle[ARG_TRACK_ID])

        private val _uiState = MutableStateFlow(EditTrackUiState())
        val uiState: StateFlow<EditTrackUiState> = _uiState.asStateFlow()

        private val _events = Channel<EditTrackUiEvent>(Channel.BUFFERED)
        val events: Flow<EditTrackUiEvent> = _events.receiveAsFlow()

        init {
            viewModelScope.launch {
                when (val result = loadEditableTrack(trackId)) {
                    is OperationResult.Success ->
                        _uiState.update { it.copy(original = result.data, edited = result.data) }
                    is OperationResult.Failure -> _events.send(EditTrackUiEvent.TrackMissing)
                }
            }
        }

        /** Nothing answers while saving (RN-10). */
        fun onCommand(command: EditTrackCommand) {
            if (_uiState.value.isSaving) {
                return
            }
            when (command) {
                is EditTrackCommand.ChangeTag -> change { it.copy(tags = it.tags + (command.field to command.text)) }
                is EditTrackCommand.ChangeType -> change { it.copy(contentType = command.contentType) }
                EditTrackCommand.Save -> save()
                EditTrackCommand.Leave -> leave()
                EditTrackCommand.KeepEditing -> _uiState.update { it.copy(isAskingToDiscard = false) }
                EditTrackCommand.Discard -> close()
            }
        }

        private fun change(edit: (EditableTrack) -> EditableTrack) =
            _uiState.update { it.copy(edited = it.edited?.let(edit), error = null) }

        private fun save() {
            val state = _uiState.value
            if (!state.canSave) {
                return
            }
            _uiState.update { it.copy(isSaving = true, error = null) }
            val command =
                MetadataCommand.EditTags(
                    trackId = trackId,
                    tagChanges = state.tagChanges,
                    contentType = state.edited?.contentType.takeIf { state.isTypeChanged },
                )
            viewModelScope.launch {
                when (val result = editTrackTags(command)) {
                    is OperationResult.Success -> _events.send(EditTrackUiEvent.Saved)
                    is OperationResult.Failure -> onFailed(result.error)
                }
            }
        }

        private suspend fun onFailed(error: DomainError) {
            if (error is DomainError.EntityNotFound || error == DomainError.FileUnavailable) {
                _events.send(EditTrackUiEvent.TrackMissing)
            } else {
                _uiState.update { it.copy(isSaving = false, error = error) }
            }
        }

        private fun leave() {
            if (_uiState.value.hasChanges) {
                _uiState.update { it.copy(isAskingToDiscard = true) }
            } else {
                close()
            }
        }

        private fun close() {
            _events.trySend(EditTrackUiEvent.Close)
        }

        companion object {
            /** Name of the argument of the destination that says which track is edited. */
            const val ARG_TRACK_ID = "trackId"
        }
    }
