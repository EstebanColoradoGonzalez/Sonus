package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory [PlaylistRepository]. [result] is what creating a playlist returns, and [renameResult] what renaming it
 * does, [addResult] what adding tracks does, [removeResult] what removing one does and [reorderResult] what moving one
 * does and [deleteResult] what deleting a playlist does; [created], [renamed], [added], [removed], [reordered] and
 * [deleted] are what was asked for.
 */
@Suppress("LongParameterList") // The result of each operation of the port.
class FakePlaylistRepository(
    playlists: List<PlaylistView> = emptyList(),
    private val result: OperationResult<PlaylistId> = OperationResult.Success(1),
    private val renameResult: OperationResult<Unit> = OperationResult.Success(Unit),
    private val addResult: OperationResult<Int> = OperationResult.Success(1),
    private val removeResult: OperationResult<Boolean> = OperationResult.Success(true),
    private val reorderResult: OperationResult<Unit> = OperationResult.Success(Unit),
    private val deleteResult: OperationResult<Unit> = OperationResult.Success(Unit),
) : PlaylistRepository {
    private val stored = MutableStateFlow(playlists)

    private val _created = mutableListOf<Pair<String, Long>>()

    /** Name and moment of creation of each one. */
    val created: List<Pair<String, Long>> = _created

    private val _renamed = mutableListOf<Pair<PlaylistView, Long>>()

    /** The playlist as it was asked to be, and moment of each change. */
    val renamed: List<Pair<PlaylistView, Long>> = _renamed

    private val _firstTracks = mutableListOf<TrackId?>()

    /** Track each playlist was created with, if any. */
    val firstTracks: List<TrackId?> = _firstTracks

    private val _added = mutableListOf<Pair<PlaylistCommand.AddTracks, Long>>()

    /** What was added to each playlist, and when. */
    val added: List<Pair<PlaylistCommand.AddTracks, Long>> = _added

    private val _removed = mutableListOf<Pair<PlaylistCommand.RemoveTrack, Long>>()

    /** What was removed from each playlist, and when. */
    val removed: List<Pair<PlaylistCommand.RemoveTrack, Long>> = _removed

    private val _reordered = mutableListOf<Pair<PlaylistCommand.Reorder, Long>>()

    /** What was moved within each playlist, and when. */
    val reordered: List<Pair<PlaylistCommand.Reorder, Long>> = _reordered

    private val _deleted = mutableListOf<PlaylistId>()

    /** Each playlist that was asked to be deleted. */
    val deleted: List<PlaylistId> = _deleted

    /** Configurable count of playlists per folder id, consumed by [countWithTracksUnder]. */
    val playlistsUnder = mutableMapOf<FolderId, Int>()

    override fun observeAll(): Flow<List<PlaylistView>> = stored

    override suspend fun create(
        name: String,
        createdAtMs: Long,
        firstTrackId: TrackId?,
    ): OperationResult<PlaylistId> {
        _created += name to createdAtMs
        _firstTracks += firstTrackId
        when (result) {
            is OperationResult.Success -> stored.update { it + PlaylistView(result.data, name, trackCount = 0) }
            is OperationResult.Failure -> Unit
        }
        return result
    }

    override suspend fun rename(
        playlistId: PlaylistId,
        newName: String,
        updatedAtMs: Long,
    ): OperationResult<Unit> {
        val playlist = PlaylistView(playlistId, newName, trackCount = 0)
        _renamed += playlist to updatedAtMs
        when (renameResult) {
            is OperationResult.Success ->
                stored.update { playlists -> playlists.map { if (it.id == playlistId) playlist else it } }
            is OperationResult.Failure -> Unit
        }
        return renameResult
    }

    override suspend fun addTracks(
        playlistId: PlaylistId,
        trackIds: List<TrackId>,
        updatedAtMs: Long,
    ): OperationResult<Int> {
        _added += PlaylistCommand.AddTracks(playlistId, trackIds) to updatedAtMs
        return addResult
    }

    override suspend fun removeTrack(
        playlistId: PlaylistId,
        trackId: TrackId,
        updatedAtMs: Long,
    ): OperationResult<Boolean> {
        _removed += PlaylistCommand.RemoveTrack(playlistId, trackId) to updatedAtMs
        return removeResult
    }

    override suspend fun reorder(
        playlistId: PlaylistId,
        orderedTrackIds: List<TrackId>,
        movedTrackId: TrackId,
        updatedAtMs: Long,
    ): OperationResult<Unit> {
        _reordered += PlaylistCommand.Reorder(playlistId, orderedTrackIds, movedTrackId) to updatedAtMs
        return reorderResult
    }

    override suspend fun delete(playlistId: PlaylistId): OperationResult<Unit> {
        _deleted += playlistId
        when (deleteResult) {
            is OperationResult.Success -> stored.update { playlists -> playlists.filter { it.id != playlistId } }
            is OperationResult.Failure -> Unit
        }
        return deleteResult
    }

    override suspend fun countWithTrack(trackId: TrackId): OperationResult<Int> = OperationResult.Success(0)

    override suspend fun countWithTracksUnder(folderId: FolderId): Int = playlistsUnder[folderId] ?: 0
}
