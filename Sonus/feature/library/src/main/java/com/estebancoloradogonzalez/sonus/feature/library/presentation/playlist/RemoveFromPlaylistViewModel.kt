package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RemoveTrackFromPlaylistUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryNode
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Takes tracks out of the playlist on screen (US-035, `TRG-PLST-04`). Saving goes on if the Listener leaves it or turns
 * the screen, and its notice waits for the library to be back.
 */
@HiltViewModel
class RemoveFromPlaylistViewModel
    @Inject
    constructor(
        private val removeTrackFromPlaylist: RemoveTrackFromPlaylistUseCase,
    ) : ViewModel() {
        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        /** Nothing is told when the track was no longer there (RN-07), so asking twice gives a single notice. */
        fun onRemove(
            trackId: TrackId,
            playlist: LibraryNode.PlaylistTracks,
        ) {
            viewModelScope.launch {
                val command = PlaylistCommand.RemoveTrack(playlist.playlistId, trackId)
                val event =
                    when (val result = removeTrackFromPlaylist(command)) {
                        is OperationResult.Success ->
                            LibraryUiEvent.TrackRemovedFromPlaylist(playlist.playlistName).takeIf { result.data }
                        is OperationResult.Failure -> LibraryUiEvent.TrackNotRemoved
                    }
                event?.let { _events.send(it) }
            }
        }
    }
