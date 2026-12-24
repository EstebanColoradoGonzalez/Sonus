package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Test Data Builder for [PlaylistCommand.AddTracks]: one track by default, as the screen asks for (US-034 RN-02). */
class AddTracksBuilder {
    private var playlistId: PlaylistId = 1
    private var trackIds: List<TrackId> = listOf(40)

    fun withPlaylistId(playlistId: PlaylistId) = apply { this.playlistId = playlistId }

    fun withTrackIds(vararg trackIds: TrackId) = apply { this.trackIds = trackIds.toList() }

    fun build(): PlaylistCommand.AddTracks = PlaylistCommand.AddTracks(playlistId, trackIds)
}
