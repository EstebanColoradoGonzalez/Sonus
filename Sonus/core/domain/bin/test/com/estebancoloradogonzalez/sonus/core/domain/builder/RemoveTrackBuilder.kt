package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Test Data Builder for [PlaylistCommand.RemoveTrack]. */
class RemoveTrackBuilder {
    private var playlistId: PlaylistId = 1
    private var trackId: TrackId = 40

    fun withPlaylistId(playlistId: PlaylistId) = apply { this.playlistId = playlistId }

    fun withTrackId(trackId: TrackId) = apply { this.trackId = trackId }

    fun build(): PlaylistCommand.RemoveTrack = PlaylistCommand.RemoveTrack(playlistId, trackId)
}
