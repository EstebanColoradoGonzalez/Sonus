package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId

/** Test Data Builder for [PlaylistCommand.Rename]. */
class RenamePlaylistBuilder {
    private var playlistId: PlaylistId = 1
    private var newName: String = "Gimnasio"

    fun withPlaylistId(playlistId: PlaylistId) = apply { this.playlistId = playlistId }

    fun withNewName(newName: String) = apply { this.newName = newName }

    fun build(): PlaylistCommand.Rename = PlaylistCommand.Rename(playlistId, newName)
}
