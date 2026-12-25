package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow

/** Port for the playlists of the Listener ([RF-05], blueprint §4). Implemented over Room in `:core:data`. */
interface PlaylistRepository {
    /** Every playlist, from the oldest to the newest. Emits again on any change. */
    fun observeAll(): Flow<List<PlaylistView>>

    /**
     * Adds a playlist, empty or with [firstTrackId] in it. Nothing is created when it returns a failure (US-032
     * Scenario 8), which is `EntityNotFound` when that track is not in the library (US-034 Scenario 7).
     */
    suspend fun create(
        name: String,
        createdAtMs: Long,
        firstTrackId: TrackId? = null,
    ): OperationResult<PlaylistId>

    /** Changes the name of a playlist, and nothing else. It keeps the one it had when it fails (US-033 Scenario 9). */
    suspend fun rename(
        playlistId: PlaylistId,
        newName: String,
        updatedAtMs: Long,
    ): OperationResult<Unit>

    /**
     * Adds [trackIds] after the last track of the playlist, leaving out the ones it already has, and returns how many
     * were added. None is when it fails, which is `EntityNotFound` when the playlist or a track does not exist.
     */
    suspend fun addTracks(
        playlistId: PlaylistId,
        trackIds: List<TrackId>,
        updatedAtMs: Long,
    ): OperationResult<Int>

    /**
     * Takes the track out of the playlist and tells whether it was there. The other tracks keep their order, and
     * nothing changes when it fails (US-035 Scenario 8).
     */
    suspend fun removeTrack(
        playlistId: PlaylistId,
        trackId: TrackId,
        updatedAtMs: Long,
    ): OperationResult<Boolean>

    /**
     * Leaves the tracks that are seen in the playlist as [orderedTrackIds], where only [movedTrackId] has a new place.
     * The ones not found keep theirs (US-036 RN-07), and the date only changes with the order. Nothing changes when it
     * fails, which is `ReorderMismatch` when the playlist is no longer the one that was reordered.
     */
    suspend fun reorder(
        playlistId: PlaylistId,
        orderedTrackIds: List<TrackId>,
        movedTrackId: TrackId,
        updatedAtMs: Long,
    ): OperationResult<Unit>

    /**
     * Deletes the playlist and its list of tracks, which stay in the library and in the other playlists (US-037 RN-01).
     * Nothing changes when it fails, which is `EntityNotFound` when the playlist does not exist.
     */
    suspend fun delete(playlistId: PlaylistId): OperationResult<Unit>

    /** How many playlists have the track (US-038 RN-13). */
    suspend fun countWithTrack(trackId: TrackId): OperationResult<Int>

    /** How many playlists have a visible track of that source folder (US-034 Scenario 15). */
    suspend fun countWithTracksUnder(folderId: FolderId): Int
}
