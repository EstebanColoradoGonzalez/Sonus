package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.ui.drag.ListDrag
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryContent

/** A track being taken to another place of the playlist [playlistId], or left there and being saved (US-036). */
data class PlaylistDragState(
    val playlistId: PlaylistId,
    val drag: ListDrag,
) {
    /** Whether [content] still has the tracks, in the same order, that the track was picked up from. */
    fun startsFrom(content: LibraryContent.PlaylistTracks): Boolean =
        content.playlistId == playlistId && content.items.map(TrackView::id) == drag.initialIds
}
