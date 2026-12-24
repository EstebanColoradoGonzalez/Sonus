package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** What a list of tracks asks for outside [LibraryViewModel]. */
internal data class TrackActions(
    val onAddToPlaylist: (TrackId) -> Unit,
    val onEdit: (TrackId) -> Unit,
    val onRemoveFromPlaylist: (TrackId, LibraryNode.PlaylistTracks) -> Unit,
)
