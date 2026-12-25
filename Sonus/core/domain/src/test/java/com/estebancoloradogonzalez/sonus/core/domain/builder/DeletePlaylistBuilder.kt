package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId

/** Test Data Builder for [PlaylistCommand.Delete]. */
class DeletePlaylistBuilder {
    private var playlistId: PlaylistId = 1

    fun withPlaylistId(playlistId: PlaylistId) = apply { this.playlistId = playlistId }

    fun build(): PlaylistCommand.Delete = PlaylistCommand.Delete(playlistId)
}
