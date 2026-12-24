package com.estebancoloradogonzalez.sonus.core.domain.command

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId

/** Intentions of the Listener over the playlists (channel C1, interfaces_contract §2.2). */
sealed interface PlaylistCommand {
    /** Creates an empty playlist (`TRG-PLST-01`). Names can be repeated (US-032 RN-03). */
    data class Create(val name: String) : PlaylistCommand

    /** Changes only the name of a playlist (`TRG-PLST-02`). It can be the one of another (US-033 Scenario 6). */
    data class Rename(
        val playlistId: PlaylistId,
        val newName: String,
    ) : PlaylistCommand
}
