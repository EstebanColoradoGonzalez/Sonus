package com.estebancoloradogonzalez.sonus.core.domain.command

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Intentions of the Listener over the playlists (channel C1, interfaces_contract §2.2). */
sealed interface PlaylistCommand {
    /**
     * Creates a playlist (`TRG-PLST-01`): empty, or with [firstTrackId] in it (US-034 RN-06). Names can be repeated
     * (US-032 RN-03).
     */
    data class Create(
        val name: String,
        val firstTrackId: TrackId? = null,
    ) : PlaylistCommand

    /** Changes only the name of a playlist (`TRG-PLST-02`). It can be the one of another (US-033 Scenario 6). */
    data class Rename(
        val playlistId: PlaylistId,
        val newName: String,
    ) : PlaylistCommand

    /** Adds [trackIds] after the last track of a playlist, in that order (`TRG-PLST-03`, US-034). */
    data class AddTracks(
        val playlistId: PlaylistId,
        val trackIds: List<TrackId>,
    ) : PlaylistCommand

    /** Takes a track out of a playlist, and only out of it (`TRG-PLST-04`, US-035 RN-01). */
    data class RemoveTrack(
        val playlistId: PlaylistId,
        val trackId: TrackId,
    ) : PlaylistCommand

    /**
     * Moves [movedTrackId] within a playlist (`TRG-PLST-05`, US-036). [orderedTrackIds] is every track that is seen in
     * it, with that one in its new place.
     */
    data class Reorder(
        val playlistId: PlaylistId,
        val orderedTrackIds: List<TrackId>,
        val movedTrackId: TrackId,
    ) : PlaylistCommand

    /** Deletes a playlist, but not its tracks (`TRG-PLST-06`, US-037). The screen has already asked to confirm it. */
    data class Delete(val playlistId: PlaylistId) : PlaylistCommand
}
