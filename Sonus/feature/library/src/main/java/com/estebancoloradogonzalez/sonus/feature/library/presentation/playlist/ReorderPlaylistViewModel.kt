package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ReorderPlaylistUseCase
import com.estebancoloradogonzalez.sonus.core.ui.drag.DragActions
import com.estebancoloradogonzalez.sonus.core.ui.drag.ListDrag
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryContent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Moves tracks within the playlist on screen (US-036, `TRG-PLST-05`), one at a time (RN-05). A drag ends if the tracks
 * of the playlist change. Once the track is dropped, saving goes on even if the Listener leaves or turns the screen,
 * and its notice waits for the library to be back.
 */
@HiltViewModel
class ReorderPlaylistViewModel
    @Inject
    constructor(
        private val reorderPlaylist: ReorderPlaylistUseCase,
    ) : ViewModel(), DragActions {
        private val _drag = MutableStateFlow<PlaylistDragState?>(null)

        /** The move in progress, from picking the track up until its new place is saved. */
        val drag: StateFlow<PlaylistDragState?> = _drag.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        private val shownPlaylist = MutableStateFlow<LibraryContent.PlaylistTracks?>(null)

        /** The list on screen that can be reordered is now [playlist], or there is none. */
        fun onListShown(playlist: LibraryContent.PlaylistTracks?) {
            shownPlaylist.value = playlist
            _drag.update { move ->
                move?.takeIf { it.drag.isDropped || (playlist != null && it.startsFrom(playlist)) }
            }
        }

        /** Picks up the track; ignored while another move is in progress. */
        override fun onDragStart(itemId: TrackId) {
            moveOf(itemId)?.let { _drag.compareAndSet(null, it) }
        }

        override fun onDragMove(place: Int) {
            _drag.update { move ->
                if (move == null || move.drag.isDropped) move else move.copy(drag = move.drag.movedTo(place))
            }
        }

        /** Leaves the dragged track where it is now; nothing is saved when it is where it started. */
        override fun onDrop() {
            val move = _drag.value?.takeIf { !it.drag.isDropped } ?: return
            if (move.drag.orderedIds == move.drag.initialIds) {
                _drag.value = null
                return
            }
            val dropped = move.copy(drag = move.drag.copy(isDropped = true))
            _drag.value = dropped
            viewModelScope.launch { save(dropped) }
        }

        /** The drag was interrupted: the track goes back to its place. */
        override fun onDragCancel() {
            _drag.update { move -> move?.takeIf { it.drag.isDropped } }
        }

        /** Ignored, without waiting, while another move is in progress. It tells the new place once it is saved. */
        override fun onMove(
            itemId: TrackId,
            step: Int,
        ) {
            val start = moveOf(itemId) ?: return
            val place = start.drag.place + step
            val move = start.copy(drag = start.drag.copy(place = place, isDropped = true))
            if (place in move.drag.initialIds.indices && _drag.compareAndSet(null, move)) {
                viewModelScope.launch {
                    if (save(move)) {
                        _events.send(LibraryUiEvent.TrackMoved(place + 1, move.drag.initialIds.size))
                    }
                }
            }
        }

        /** The track just picked up from the list on screen, or `null` when it is not in it. */
        private fun moveOf(trackId: TrackId): PlaylistDragState? =
            shownPlaylist.value?.let { playlist ->
                ListDrag
                    .of(trackId, playlist.items.map(TrackView::id))
                    ?.let { PlaylistDragState(playlist.playlistId, it) }
            }

        /**
         * Saves the [dropped] track and returns whether it was. Its result is shown until the list has it, so the track
         * does not go back for a moment. Nothing is told when the playlist had changed (Scenario 8).
         */
        private suspend fun save(dropped: PlaylistDragState): Boolean {
            val command = PlaylistCommand.Reorder(dropped.playlistId, dropped.drag.orderedIds, dropped.drag.itemId)
            val result = reorderPlaylist(command)
            when (result) {
                is OperationResult.Success ->
                    withTimeoutOrNull(SAVED_LIST_TIMEOUT_MS) {
                        shownPlaylist.first { it != null && !dropped.startsFrom(it) }
                    }
                is OperationResult.Failure ->
                    if (result.error != DomainError.ReorderMismatch) {
                        _events.send(LibraryUiEvent.PlaylistNotReordered)
                    }
            }
            _drag.value = null
            return result is OperationResult.Success
        }

        private companion object {
            const val SAVED_LIST_TIMEOUT_MS = 500L
        }
    }
