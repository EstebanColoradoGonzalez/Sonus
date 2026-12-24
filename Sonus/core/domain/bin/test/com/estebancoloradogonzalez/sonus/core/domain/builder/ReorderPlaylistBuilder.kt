package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Test Data Builder for [PlaylistCommand.Reorder]. */
class ReorderPlaylistBuilder {
    private var playlistId: PlaylistId = 1
    private var orderedTrackIds: List<TrackId> = listOf(43, 40, 41, 42)
    private var movedTrackId: TrackId = 43

    fun withPlaylistId(playlistId: PlaylistId) = apply { this.playlistId = playlistId }

    fun withMove(
        movedTrackId: TrackId,
        orderedTrackIds: List<TrackId>,
    ) = apply {
        this.movedTrackId = movedTrackId
        this.orderedTrackIds = orderedTrackIds
    }

    fun build(): PlaylistCommand.Reorder = PlaylistCommand.Reorder(playlistId, orderedTrackIds, movedTrackId)
}
