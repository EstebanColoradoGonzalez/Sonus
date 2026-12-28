package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import android.content.Context
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.core.ui.R as CoreUiR

/**
 * One-shot events of the library screen (channel C2, ephemeral). Travel through a `Channel`, never in
 * `UiState`, so they are not re-emitted on recomposition (coding-standards §4.2). US-013 Slice A: the
 * successful tap-to-play navigates to the full player; an empty playable context surfaces a
 * non-blocking notice (`ERR_EMPTY_PLAYABLE_QUEUE`, Escenario 9).
 */
sealed interface LibraryUiEvent {
    /** Event whose text is always the same. */
    sealed interface Notice : LibraryUiEvent

    data object NavigateToPlayer : LibraryUiEvent

    data object PlaybackUnavailable : LibraryUiEvent

    /** The track was added to the queue at the place given by [mode] (US-020). */
    data class TrackEnqueued(val mode: EnqueueMode) : LibraryUiEvent

    /** Nothing was added: there is no session (US-020 Scenario 9). */
    data object EnqueueWithoutSession : LibraryUiEvent

    /** The track is no longer in the library (US-020 Scenario 11, US-034 Scenario 7, US-038 Scenario 9). */
    data object TrackMissing : LibraryUiEvent

    /** The track is now the last one of the playlist (US-034 Scenario 1), which may be new (Scenario 3). */
    data class TrackAddedToPlaylist(val playlistName: String) : LibraryUiEvent

    /** Nothing was added: the playlist already had the track (US-034 Scenario 2). */
    data class TrackAlreadyInPlaylist(val playlistName: String) : LibraryUiEvent

    /** The track is no longer in the playlist (US-035 Scenario 1). */
    data class TrackRemovedFromPlaylist(val playlistName: String) : LibraryUiEvent

    /** The track is still in its playlist: the change could not be saved (US-035 Scenario 8). */
    data object TrackNotRemoved : LibraryUiEvent

    /** The playlist keeps its order: the new one could not be saved (US-036 Scenario 7). */
    data object PlaylistNotReordered : LibraryUiEvent

    /** The track is now at [place] of the [total] of its playlist. Only the screen reader tells it (US-036). */
    data class TrackMoved(val place: Int, val total: Int) : LibraryUiEvent

    /** Something was asked to be deleted from its list. */
    sealed interface Deletion : Notice

    /** The playlist is no longer in the list (US-037 Scenario 1). */
    data object PlaylistDeleted : Deletion

    /** The file is no longer in the device, nor its track anywhere in Sonus (US-038 Scenario 1). */
    data object FileDeleted : Deletion

    /** The file is still there: what must be told before deleting it could not be read (US-038). */
    data object FileNotDeleted : Deletion

    /** Notice about the artwork of an album (US-043). */
    sealed interface AlbumArtwork : Notice

    /** Every track has the new one (Scenario 4). */
    data object AlbumArtworkChanged : AlbumArtwork

    /** No track has any (Scenario 5). */
    data object AlbumArtworkRemoved : AlbumArtwork

    /** There is no track to change right now. */
    data object AlbumArtworkUnchangeable : AlbumArtwork

    /** Nothing changed: the files are being scanned or saved (RN-13). */
    data object AlbumArtworkBusy : AlbumArtwork

    /** The image chosen cannot be opened (Scenario 9). */
    data object ImageUnreadable : AlbumArtwork

    /** The list must show the [playlist], as soon as it has it as it was saved. */
    sealed interface PlaylistSaved : LibraryUiEvent {
        val playlist: PlaylistView
    }

    /** The playlist was created (US-032 Scenario 1). */
    data class PlaylistCreated(override val playlist: PlaylistView) : PlaylistSaved

    /** The playlist has its new name (US-033 Scenario 1). */
    data class PlaylistRenamed(override val playlist: PlaylistView) : PlaylistSaved
}

/** Text that tells the event, or `null` when it leads to the full player instead. */
internal fun LibraryUiEvent.message(context: Context): String? =
    when (this) {
        LibraryUiEvent.NavigateToPlayer -> null
        LibraryUiEvent.PlaybackUnavailable -> context.getString(R.string.player_empty_playable_queue)
        is LibraryUiEvent.TrackEnqueued -> context.getString(mode.noticeRes())
        LibraryUiEvent.EnqueueWithoutSession -> context.getString(R.string.library_enqueue_no_session)
        LibraryUiEvent.TrackMissing -> context.getString(R.string.library_track_missing)
        is LibraryUiEvent.TrackAddedToPlaylist -> context.getString(R.string.library_added_to_playlist, playlistName)
        is LibraryUiEvent.TrackAlreadyInPlaylist ->
            context.getString(R.string.library_already_in_playlist, playlistName)
        is LibraryUiEvent.TrackRemovedFromPlaylist ->
            context.getString(R.string.library_removed_from_playlist, playlistName)
        LibraryUiEvent.TrackNotRemoved -> context.getString(R.string.library_remove_from_playlist_error)
        LibraryUiEvent.PlaylistNotReordered -> context.getString(R.string.library_reorder_playlist_error)
        is LibraryUiEvent.Notice -> context.getString(noticeRes())
        is LibraryUiEvent.TrackMoved -> context.getString(CoreUiR.string.drag_moved, place, total)
        is LibraryUiEvent.PlaylistSaved -> context.getString(noticeRes())
    }

private fun LibraryUiEvent.Notice.noticeRes(): Int =
    when (this) {
        is LibraryUiEvent.Deletion -> noticeRes()
        is LibraryUiEvent.AlbumArtwork -> noticeRes()
    }

private fun LibraryUiEvent.Deletion.noticeRes(): Int =
    when (this) {
        LibraryUiEvent.PlaylistDeleted -> R.string.library_playlist_deleted
        LibraryUiEvent.FileDeleted -> R.string.library_file_deleted
        LibraryUiEvent.FileNotDeleted -> R.string.delete_file_error
    }

private fun LibraryUiEvent.AlbumArtwork.noticeRes(): Int =
    when (this) {
        LibraryUiEvent.AlbumArtworkChanged -> R.string.album_artwork_changed
        LibraryUiEvent.AlbumArtworkRemoved -> R.string.album_artwork_removed
        LibraryUiEvent.AlbumArtworkUnchangeable -> R.string.album_artwork_unchangeable
        LibraryUiEvent.AlbumArtworkBusy -> R.string.album_artwork_busy
        LibraryUiEvent.ImageUnreadable -> R.string.artwork_unreadable
    }

private fun LibraryUiEvent.PlaylistSaved.noticeRes(): Int =
    when (this) {
        is LibraryUiEvent.PlaylistCreated -> R.string.library_playlist_created
        is LibraryUiEvent.PlaylistRenamed -> R.string.library_playlist_renamed
    }

private fun EnqueueMode.noticeRes(): Int =
    when (this) {
        EnqueueMode.PLAY_NEXT -> R.string.library_added_next
        EnqueueMode.APPEND -> R.string.library_added_to_queue
    }
