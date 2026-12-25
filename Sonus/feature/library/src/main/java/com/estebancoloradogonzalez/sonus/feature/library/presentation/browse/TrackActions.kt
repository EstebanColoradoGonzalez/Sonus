package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.feature.library.presentation.delete.DeleteFileCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.delete.DeleteFileViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RemoveFromPlaylistViewModel

/** What a list of tracks asks for outside [LibraryViewModel]. */
internal data class TrackActions(
    val onAddToPlaylist: (TrackId) -> Unit,
    val onEdit: (TrackId) -> Unit,
    val onRemoveFromPlaylist: (TrackId, LibraryNode.PlaylistTracks) -> Unit,
    val onDeleteFile: (TrackView) -> Unit,
)

/** Sends each action to the one that does it. */
internal fun trackActions(
    add: AddToPlaylistViewModel,
    onEdit: (TrackId) -> Unit,
    remove: RemoveFromPlaylistViewModel,
    delete: DeleteFileViewModel,
) = TrackActions(
    onAddToPlaylist = { add.onCommand(AddToPlaylistCommand.Open(it)) },
    onEdit = onEdit,
    onRemoveFromPlaylist = remove::onRemove,
    onDeleteFile = { delete.onCommand(DeleteFileCommand.Open(it)) },
)
