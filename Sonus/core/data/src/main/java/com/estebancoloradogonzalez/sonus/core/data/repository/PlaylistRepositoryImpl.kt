package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaylistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaylistTrackCrossRef
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Room-backed implementation of [PlaylistRepository] (blueprint §3, C-03). */
@Suppress("TooManyFunctions") // Every operation of the port and what they share.
class PlaylistRepositoryImpl
    @Inject
    constructor(
        private val database: SonusDatabase,
        private val dao: PlaylistDao,
        private val trackDao: TrackDao,
    ) : PlaylistRepository {
        override fun observeAll(): Flow<List<PlaylistView>> = dao.observeAll()

        override suspend fun create(
            name: String,
            createdAtMs: Long,
            firstTrackId: TrackId?,
        ): OperationResult<PlaylistId> =
            inTransaction {
                if (firstTrackId != null && !isInLibrary(firstTrackId)) {
                    OperationResult.Failure(DomainError.EntityNotFound(TRACK, firstTrackId))
                } else {
                    val playlist = Playlist(name = name, createdAtMs = createdAtMs, updatedAtMs = createdAtMs)
                    val playlistId = dao.insert(playlist)
                    if (firstTrackId != null) {
                        dao.insertTrack(PlaylistTrackCrossRef(playlistId, firstTrackId, position = 0))
                    }
                    OperationResult.Success(playlistId)
                }
            }

        override suspend fun rename(
            playlistId: PlaylistId,
            newName: String,
            updatedAtMs: Long,
        ): OperationResult<Unit> =
            inTransaction {
                if (dao.rename(playlistId, newName, updatedAtMs) > 0) {
                    OperationResult.Success(Unit)
                } else {
                    OperationResult.Failure(DomainError.EntityNotFound(PLAYLIST, playlistId))
                }
            }

        override suspend fun addTracks(
            playlistId: PlaylistId,
            trackIds: List<TrackId>,
            updatedAtMs: Long,
        ): OperationResult<Int> =
            inTransaction {
                val missing = trackIds.firstOrNull { !isInLibrary(it) }
                when {
                    !dao.exists(playlistId) -> OperationResult.Failure(DomainError.EntityNotFound(PLAYLIST, playlistId))
                    missing != null -> OperationResult.Failure(DomainError.EntityNotFound(TRACK, missing))
                    else -> OperationResult.Success(append(playlistId, trackIds, updatedAtMs))
                }
            }

        /** The track may be of any availability, or no longer exist (US-035 RN-02, RN-08). */
        override suspend fun removeTrack(
            playlistId: PlaylistId,
            trackId: TrackId,
            updatedAtMs: Long,
        ): OperationResult<Boolean> =
            inTransaction {
                val isRemoved = dao.deleteTrack(playlistId, trackId) > 0
                if (isRemoved) {
                    dao.updateDate(playlistId, updatedAtMs)
                }
                OperationResult.Success(isRemoved)
            }

        /** The positions are left without gaps, even if there were some (`[F-8]`). */
        override suspend fun reorder(
            playlistId: PlaylistId,
            orderedTrackIds: List<TrackId>,
            movedTrackId: TrackId,
            updatedAtMs: Long,
        ): OperationResult<Unit> =
            inTransaction {
                val current = dao.getTracks(playlistId).map { it.trackId }
                val order = PlaylistOrder(current, dao.getMissingTrackIds(playlistId).toSet())
                when (val reordered = order.moving(orderedTrackIds, movedTrackId)) {
                    null -> OperationResult.Failure(DomainError.ReorderMismatch)
                    current -> OperationResult.Success(Unit)
                    else -> {
                        dao.releasePositions(playlistId)
                        dao.updateTracks(
                            reordered.mapIndexed { position, id -> PlaylistTrackCrossRef(playlistId, id, position) },
                        )
                        dao.updateDate(playlistId, updatedAtMs)
                        OperationResult.Success(Unit)
                    }
                }
            }

        override suspend fun delete(playlistId: PlaylistId): OperationResult<Unit> =
            inTransaction {
                if (dao.delete(playlistId) > 0) {
                    OperationResult.Success(Unit)
                } else {
                    OperationResult.Failure(DomainError.EntityNotFound(PLAYLIST, playlistId))
                }
            }

        override suspend fun countWithTrack(trackId: TrackId): OperationResult<Int> =
            inTransaction { OperationResult.Success(dao.countByTrack(trackId)) }

        override suspend fun countWithTracksUnder(folderId: FolderId): Int = dao.countBySourceFolder(folderId)

        /** The date only changes with the tracks. */
        private suspend fun append(
            playlistId: PlaylistId,
            trackIds: List<TrackId>,
            updatedAtMs: Long,
        ): Int {
            val added =
                trackIds.count { trackId ->
                    dao.insertTrack(PlaylistTrackCrossRef(playlistId, trackId, dao.nextPosition(playlistId))) != IGNORED
                }
            if (added > 0) {
                dao.updateDate(playlistId, updatedAtMs)
            }
            return added
        }

        /** A track that Sonus did not find when playing it is in no list, so it cannot be added (US-034 Scenario 7). */
        private suspend fun isInLibrary(trackId: TrackId): Boolean =
            trackDao.findById(trackId).let { it != null && it.availability != TrackAvailability.MISSING }

        /** Everything is written or nothing is, so a failure leaves nothing behind (US-034 RN-06). */
        @Suppress("SwallowedException") // Captured at the border and told as a typed error (P1).
        private suspend fun <T> inTransaction(write: suspend () -> OperationResult<T>): OperationResult<T> =
            try {
                database.withTransaction { write() }
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.StorageIo)
            }

        private companion object {
            const val PLAYLIST = "playlist"
            const val TRACK = "track"
            const val IGNORED = -1L
        }
    }
