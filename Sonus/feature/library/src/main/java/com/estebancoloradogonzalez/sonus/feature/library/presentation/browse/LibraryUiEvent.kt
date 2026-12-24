package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import android.content.Context
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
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

    /** Nothing was added: the track is no longer in the library (US-020 Scenario 11, US-034 Scenario 7). */
    data object TrackMissing : LibraryUiEvent

    /** The track is now the last one of the playlist (US-034 Scenario 1), which may be new (Scenario 3). */
    data class TrackAddedToPlaylist(val playlistName: String) : LibraryUiEvent

    /** Nothing was added: the playlist already had the track (US-034 Scenario 2). */
    data class TrackAlreadyInPlaylist(val playlistName: String) : LibraryUiEvent

    /** The track is no longer in the playlist (US-035 Scenario 1). */
    data class TrackRemovedFromPlaylist(val playlistName: String) : LibraryUiEvent

    /** The track is still in its playlist: the change could not be saved (US-035 Scenario 8). */
    data object TrackNotRemoved : LibraryUiEvent

    /** The list must show the [playlist], as soon as it has it as it was saved. */
    sealed interface PlaylistSaved : LibraryUiEvent {
        val playlist: PlaylistView
    }

    /** The playlist was created (US-032 Scenario 1). */
    data class PlaylistCreated(override val playlist: PlaylistView) : PlaylistSaved

    /** The playlist has its new name (US-033 Scenario 1). */
    data class PlaylistRenamed(override val playlist: PlaylistView) : PlaylistSaved
}

/** Notice that tells the event, or `null` when it leads to the full player instead. */
internal fun LibraryUiEvent.message(context: Context): String? =
    when (this) {
        LibraryUiEvent.NavigateToPlayer -> null
        LibraryUiEvent.PlaybackUnavailable -> context.getString(R.string.player_empty_playable_queue)
        is LibraryUiEvent.TrackEnqueued ->
            when (mode) {
                EnqueueMode.PLAY_NEXT -> context.getString(R.string.library_added_next)
                EnqueueMode.APPEND -> context.getString(R.string.library_added_to_queue)
            }
        LibraryUiEvent.EnqueueWithoutSession -> context.getString(R.string.library_enqueue_no_session)
        LibraryUiEvent.TrackMissing -> context.getString(R.string.library_track_missing)
        is LibraryUiEvent.TrackAddedToPlaylist -> context.getString(R.string.library_added_to_playlist, playlistName)
        is LibraryUiEvent.TrackAlreadyInPlaylist ->
            context.getString(R.string.library_already_in_playlist, playlistName)
        is LibraryUiEvent.TrackRemovedFromPlaylist ->
            context.getString(R.string.library_removed_from_playlist, playlistName)
        LibraryUiEvent.TrackNotRemoved -> context.getString(R.string.library_remove_from_playlist_error)
        is LibraryUiEvent.PlaylistCreated -> context.getString(R.string.library_playlist_created)
        is LibraryUiEvent.PlaylistRenamed -> context.getString(R.string.library_playlist_renamed)
    }
