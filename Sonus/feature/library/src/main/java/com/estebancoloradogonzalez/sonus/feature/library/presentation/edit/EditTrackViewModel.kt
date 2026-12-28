package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumNumbering
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.albumKey
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.EditTrackTagsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LoadEditableTrackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumNumberingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveTypeFileStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the form that corrects a track (US-031, `TRG-META-01`). What is written survives turning the screen and
 * the system closing the app (US-043 RN-14); saving, only the first. Holds no business rule nor I/O: both belong to the
 * domain.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class EditTrackViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val loadEditableTrack: LoadEditableTrackUseCase,
        private val editTrackTags: EditTrackTagsUseCase,
        private val observeAlbumNumbering: ObserveAlbumNumberingUseCase,
        private val artwork: EditTrackArtworkUseCases,
        private val observeTypeFileState: ObserveTypeFileStateUseCase,
    ) : ViewModel() {
        private val trackId: TrackId = checkNotNull(savedStateHandle[ARG_TRACK_ID])

        private val draft = EditTrackDraft(savedStateHandle, artwork)

        /** The image being opened, if any. */
        private var preparing: Job? = null

        private val _uiState = MutableStateFlow(EditTrackUiState())
        val uiState: StateFlow<EditTrackUiState> = _uiState.asStateFlow()

        private val _events = Channel<EditTrackUiEvent>(Channel.BUFFERED)
        val events: Flow<EditTrackUiEvent> = _events.receiveAsFlow()

        init {
            viewModelScope.launch {
                when (val result = loadEditableTrack(trackId)) {
                    is OperationResult.Success -> {
                        val artworkChange = draft.restoreArtwork()
                        _uiState.update {
                            it.copy(
                                original = result.data,
                                edited = draft.restore(result.data),
                                // The picker may have answered before.
                                artworkChange = it.artworkChange ?: artworkChange,
                            )
                        }
                    }
                    is OperationResult.Failure -> closeWith(EditTrackUiEvent.TrackMissing)
                }
            }
            viewModelScope.launch {
                observeTypeFileState(trackId).collect { state -> _uiState.update { it.copy(typeFileState = state) } }
            }
            viewModelScope.launch {
                uiState
                    .map { it.album }
                    .distinctUntilChanged()
                    .debounce { if (_uiState.value.isAlbumWritten(it)) ALBUM_DEBOUNCE_MS else IMMEDIATE_MS }
                    .distinctUntilChanged()
                    .flatMapLatest { album -> album?.let { observeAlbumNumbering(trackId, it) } ?: flowOf(null) }
                    .collect { result -> _uiState.update { it.withNumbering(result) } }
            }
        }

        /** Nothing answers while saving (RN-10). */
        fun onCommand(command: EditTrackCommand) {
            if (_uiState.value.isSaving) {
                return
            }
            when (command) {
                is EditTrackCommand.ChangeTag -> change { it.withTag(command.field, command.text) }
                is EditTrackCommand.ChangeType -> change { it.copy(contentType = command.contentType) }
                EditTrackCommand.UseFreeNumber -> useFreeNumber()
                EditTrackCommand.ToggleAlbumTracks ->
                    _uiState.update { it.copy(areAllAlbumTracksShown = !it.areAllAlbumTracksShown) }
                is EditTrackCommand.ChooseArtwork -> chooseArtwork(command.uri)
                EditTrackCommand.RemoveArtwork -> removeArtwork()
                EditTrackCommand.Save -> save()
                EditTrackCommand.Leave -> leave()
                EditTrackCommand.KeepEditing -> _uiState.update { it.copy(isAskingToDiscard = false) }
                EditTrackCommand.Discard -> closeWith(EditTrackUiEvent.Close)
            }
        }

        private fun change(edit: (EditableTrack) -> EditableTrack) {
            _uiState.update { it.copy(edited = it.edited?.let(edit), error = null) }
            _uiState.value.edited?.let(draft::keep)
        }

        private fun useFreeNumber() {
            val state = _uiState.value
            if (state.canUseOfferedNumber) {
                change { it.withTag(TagField.TRACK_NUMBER, state.offeredNumber?.toString().orEmpty()) }
            }
        }

        private fun chooseArtwork(uri: String) {
            preparing?.cancel()
            _uiState.update { it.copy(isPreparingArtwork = true) }
            preparing =
                viewModelScope.launch {
                    when (val image = artwork.prepare(uri)) {
                        is OperationResult.Success -> changeArtwork(ArtworkChange.Replace(image.data))
                        is OperationResult.Failure -> {
                            _uiState.update { it.copy(isPreparingArtwork = false) }
                            _events.send(EditTrackUiEvent.ImageUnreadable)
                        }
                    }
                }
        }

        /** Without an image in the file there is nothing to remove from it, only the one chosen to forget. */
        private fun removeArtwork() {
            val change = ArtworkChange.Remove.takeIf { _uiState.value.original?.artwork != null }
            preparing = viewModelScope.launch { changeArtwork(change) }
        }

        private suspend fun changeArtwork(change: ArtworkChange?) {
            draft.keep(change)
            _uiState.update { it.copy(artworkChange = change, isPreparingArtwork = false, error = null) }
        }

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
                    artwork = state.artworkChange,
                )
            viewModelScope.launch {
                when (val result = editTrackTags(command)) {
                    is OperationResult.Success -> closeWith(EditTrackUiEvent.Saved)
                    is OperationResult.Failure -> onFailed(result.error)
                }
            }
        }

        private fun onFailed(error: DomainError) {
            if (error is DomainError.EntityNotFound || error == DomainError.FileUnavailable) {
                closeWith(EditTrackUiEvent.TrackMissing)
            } else {
                _uiState.update { it.copy(isSaving = false, error = error) }
            }
        }

        private fun leave() {
            if (_uiState.value.hasChanges) {
                _uiState.update { it.copy(isAskingToDiscard = true) }
            } else {
                closeWith(EditTrackUiEvent.Close)
            }
        }

        /** Nothing of the form is left behind (US-043 RN-14). */
        private fun closeWith(event: EditTrackUiEvent) {
            viewModelScope.launch {
                preparing?.cancelAndJoin()
                draft.discard()
                _events.send(event)
            }
        }

        companion object {
            /** Name of the argument of the destination that says which track is edited. */
            const val ARG_TRACK_ID = "trackId"

            /** Leaves half of the 500 ms of US-042 RN-08 to read and draw. */
            private const val ALBUM_DEBOUNCE_MS = 250L
            private const val IMMEDIATE_MS = 0L
        }
    }

/** Whether the Listener may still be writing [album]. The one that the track already had is not awaited. */
private fun EditTrackUiState.isAlbumWritten(album: AlbumKey?): Boolean = album != null && album != original?.albumKey()

/** The list of another album starts folded, and the same one stays as it was (US-042). */
private fun EditTrackUiState.withNumbering(result: OperationResult<AlbumNumbering>?): EditTrackUiState {
    val received =
        when (result) {
            is OperationResult.Success -> result.data
            is OperationResult.Failure, null -> null
        }
    return copy(
        numbering = received,
        isNumberingUnavailable = result is OperationResult.Failure,
        areAllAlbumTracksShown = areAllAlbumTracksShown && numbering?.album == received?.album,
    )
}

private fun EditableTrack.withTag(
    field: TagField,
    text: String,
) = copy(tags = tags + (field to text))
