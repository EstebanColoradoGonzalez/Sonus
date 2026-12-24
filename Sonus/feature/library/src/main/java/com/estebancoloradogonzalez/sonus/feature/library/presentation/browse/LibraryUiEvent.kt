package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.feature.library.R

/**
 * One-shot events of the library screen (channel C2, ephemeral). Travel through a `Channel`, never in
 * `UiState`, so they are not re-emitted on recomposition (coding-standards §4.2). US-013 Slice A: the
 * successful tap-to-play navigates to the full player; an empty playable context surfaces a
 * non-blocking notice (`ERR_EMPTY_PLAYABLE_QUEUE`, Escenario 9).
 */
sealed interface LibraryUiEvent {
    data object NavigateToPlayer : LibraryUiEvent

    data object PlaybackUnavailable : LibraryUiEvent

    /** The track was added to the queue at the place given by [mode] (US-020). */
    data class TrackEnqueued(val mode: EnqueueMode) : LibraryUiEvent

    /** Nothing was added: there is no session (US-020 Scenario 9). */
    data object EnqueueWithoutSession : LibraryUiEvent

    /** Nothing was added: the track is no longer in the library (US-020 Scenario 11). */
    data object EnqueueTrackMissing : LibraryUiEvent

    /** The playlist was created, and the list must show it (US-032 Scenario 1). */
    data class PlaylistCreated(val playlistId: PlaylistId) : LibraryUiEvent
}

/** Notice that tells the event, or `null` when it leads to the full player instead. */
internal fun LibraryUiEvent.messageRes(): Int? =
    when (this) {
        LibraryUiEvent.NavigateToPlayer -> null
        LibraryUiEvent.PlaybackUnavailable -> R.string.player_empty_playable_queue
        is LibraryUiEvent.TrackEnqueued ->
            when (mode) {
                EnqueueMode.PLAY_NEXT -> R.string.library_added_next
                EnqueueMode.APPEND -> R.string.library_added_to_queue
            }
        LibraryUiEvent.EnqueueWithoutSession -> R.string.library_enqueue_no_session
        LibraryUiEvent.EnqueueTrackMissing -> R.string.library_enqueue_track_missing
        is LibraryUiEvent.PlaylistCreated -> R.string.library_playlist_created
    }
