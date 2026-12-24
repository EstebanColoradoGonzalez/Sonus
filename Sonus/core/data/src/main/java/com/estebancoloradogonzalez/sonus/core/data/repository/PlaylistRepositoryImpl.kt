package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaylistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.data.mapper.toView
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Room-backed implementation of [PlaylistRepository] (blueprint §3, C-03). */
class PlaylistRepositoryImpl
    @Inject
    constructor(
        private val dao: PlaylistDao,
    ) : PlaylistRepository {
        override fun observeAll(): Flow<List<PlaylistView>> =
            dao.observeAll().map { playlists -> playlists.map { it.toView() } }

        /** The insertion is a single statement, so a failure leaves nothing behind. */
        @Suppress("SwallowedException") // Captured at the border and told as a typed error (P1).
        override suspend fun create(
            name: String,
            createdAtMs: Long,
        ): OperationResult<PlaylistId> =
            try {
                val playlist = Playlist(name = name, createdAtMs = createdAtMs, updatedAtMs = createdAtMs)
                OperationResult.Success(dao.insert(playlist))
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.StorageIo)
            }

        /** The update is a single statement, so a failure leaves the name as it was. */
        @Suppress("SwallowedException") // Captured at the border and told as a typed error (P1).
        override suspend fun rename(
            playlistId: PlaylistId,
            newName: String,
            updatedAtMs: Long,
        ): OperationResult<Unit> =
            try {
                if (dao.rename(playlistId, newName, updatedAtMs) > 0) {
                    OperationResult.Success(Unit)
                } else {
                    OperationResult.Failure(DomainError.EntityNotFound(PLAYLIST, playlistId))
                }
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.StorageIo)
            }

        private companion object {
            const val PLAYLIST = "playlist"
        }
    }
