package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.AddTracksToPlaylistUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListPlaylistsUseCase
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
 * Drives the dialog that adds a track to a playlist (US-034, `TRG-PLST-03`). It survives turning the screen, and so
 * does saving. Its notices are the ones of the library, where the dialog opens.
 */
@HiltViewModel
class AddToPlaylistViewModel
    @Inject
    constructor(
        private val listPlaylists: ListPlaylistsUseCase,
        private val addTracksToPlaylist: AddTracksToPlaylistUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AddToPlaylistUiState())
        val uiState: StateFlow<AddToPlaylistUiState> = _uiState.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        /** The playlists are only observed while the dialog is open. */
        private var listing: Job? = null

        /** Nothing answers while saving, so each order adds the track once (RN-05). */
        fun onCommand(command: AddToPlaylistCommand) {
            if (_uiState.value.isSaving) {
                return
            }
            when (command) {
                is AddToPlaylistCommand.Open -> open(command.trackId)
                is AddToPlaylistCommand.Add -> _uiState.value.trackId?.let { add(it, command.playlist) }
                AddToPlaylistCommand.NewPlaylist -> _uiState.update { it.copy(hasFailed = false) }
                AddToPlaylistCommand.Close -> close()
            }
        }

        private fun open(trackId: TrackId) {
            close()
            _uiState.update { AddToPlaylistUiState(trackId = trackId) }
            listing =
                viewModelScope.launch {
                    listPlaylists().collect { playlists -> _uiState.update { it.copy(playlists = playlists) } }
                }
        }

        private fun close() {
            listing?.cancel()
            _uiState.update { AddToPlaylistUiState() }
        }

        private fun add(
            trackId: TrackId,
            playlist: PlaylistView,
        ) {
            _uiState.update { it.copy(isSaving = true, hasFailed = false) }
            viewModelScope.launch {
                val event =
                    when (val result = addTracksToPlaylist(PlaylistCommand.AddTracks(playlist.id, listOf(trackId)))) {
                        is OperationResult.Success ->
                            if (result.data > 0) {
                                LibraryUiEvent.TrackAddedToPlaylist(playlist.name)
                            } else {
                                LibraryUiEvent.TrackAlreadyInPlaylist(playlist.name)
                            }
                        is OperationResult.Failure ->
                            LibraryUiEvent.TrackMissing.takeIf { result.error.isAbout(trackId) }
                    }
                if (event == null) {
                    _uiState.update { it.copy(isSaving = false, hasFailed = true) }
                } else {
                    close()
                    _events.send(event)
                }
            }
        }

        /** The track is what does not exist, and not the playlist. */
        private fun DomainError.isAbout(trackId: TrackId): Boolean = this == DomainError.EntityNotFound(TRACK, trackId)

        private companion object {
            const val TRACK = "track"
        }
    }
