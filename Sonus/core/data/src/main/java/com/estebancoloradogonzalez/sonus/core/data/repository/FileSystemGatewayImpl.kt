package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditTransaction
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.data.local.saf.SafDataSource
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.FileSystemGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackFileReservation
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackWithdrawal
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * Deletes files over SAF (blueprint C-04, `TRG-FILE-01`). Checks that it can be done in the order of US-038 RN-06,
 * deletes the file first, and only then takes the track out of the library and of the engine (RN-05).
 */
@Suppress("LongParameterList") // One collaborator per check and per place that the track leaves.
class FileSystemGatewayImpl
    @Inject
    constructor(
        private val trackDao: TrackDao,
        private val sourceFolderDao: SourceFolderDao,
        private val catalogSynchronizer: CatalogSynchronizer,
        private val metadataEditor: MetadataEditor,
        private val edits: TagEditTransaction,
        private val audioFiles: AudioFileDataSource,
        private val safDataSource: SafDataSource,
        private val permissions: SafPermissionGateway,
        private val reservation: TrackFileReservation,
        private val withdrawal: TrackWithdrawal,
        private val libraryWriteLock: LibraryWriteLock,
        private val dispatcherProvider: DispatcherProvider,
    ) : FileSystemGateway {
        override suspend fun fileNameOf(trackId: TrackId): OperationResult<String?> =
            withContext(dispatcherProvider.io) {
                returningFailures {
                    val uri = trackDao.findUriById(trackId)
                    if (uri == null) notFound(trackId) else OperationResult.Success(audioFiles.nameOf(uri))
                }
            }

        /** The system may cancel whoever asked for it, but the library must not keep a file that was deleted. */
        override suspend fun delete(trackId: TrackId): OperationResult<Unit> =
            withContext(NonCancellable + dispatcherProvider.io) {
                returningFailures {
                    if (trackDao.findById(trackId) == null) {
                        notFound(trackId)
                    } else {
                        libraryWriteLock.ifFree {
                            // An edit left halfway would still have the file reserved.
                            metadataEditor.recoverInterrupted()
                            deleteWhileLocked(trackId)
                        } ?: OperationResult.Failure(DomainError.ScanInProgress)
                    }
                }
            }

        private suspend fun deleteWhileLocked(trackId: TrackId): OperationResult<Unit> {
            // A scan may have taken it out right before.
            val track = trackDao.findById(trackId) ?: return notFound(trackId)
            val treeUri = sourceFolderDao.findById(track.sourceFolderId)?.treeUri
            return if (treeUri == null || !permissions.hasWritePermission(treeUri)) {
                OperationResult.Failure(DomainError.PermissionRevoked)
            } else {
                deleteReserved(track)
            }
        }

        /** Until the track leaves the queue, the engine must not find out by itself that the file is gone. */
        private suspend fun deleteReserved(track: Track): OperationResult<Unit> {
            reservation.reserveForDeletion(track.uri)
            return try {
                val wasThere = deleteFile(track.uri)
                edits.pending().filter { it.trackId == track.id }.forEach(edits::abandon)
                purge(track, wasThere)
            } finally {
                reservation.release(track.uri)
            }
        }

        /** Returns `false` when the file was already gone, maybe since it was checked. */
        private suspend fun deleteFile(uri: String): Boolean {
            if (safDataSource.isMissing(uri)) {
                return false
            }
            return try {
                audioFiles.delete(uri)
                true
            } catch (error: IOException) {
                if (safDataSource.isMissing(uri)) false else throw error
            } catch (error: SecurityException) {
                if (safDataSource.isMissing(uri)) false else throw error
            }
        }

        @Suppress("SwallowedException") // Translated to a value at this border (principle P1).
        private suspend fun purge(
            track: Track,
            wasThere: Boolean,
        ): OperationResult<Unit> =
            try {
                withdrawal.withdraw(track.id) { catalogSynchronizer.remove(track.id) }
                if (wasThere) {
                    OperationResult.Success(Unit)
                } else {
                    OperationResult.Failure(DomainError.FileUnavailable)
                }
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.CatalogNotUpdated)
            }

        @Suppress("SwallowedException") // Translated to a value at this border (principle P1).
        private inline fun <T> returningFailures(operation: () -> OperationResult<T>): OperationResult<T> =
            try {
                operation()
            } catch (error: SecurityException) {
                OperationResult.Failure(DomainError.PermissionRevoked)
            } catch (error: IOException) {
                OperationResult.Failure(DomainError.StorageIo)
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.StorageIo)
            }

        private fun notFound(trackId: TrackId) = OperationResult.Failure(DomainError.EntityNotFound(TRACK, trackId))

        private companion object {
            const val TRACK = "track"
        }
    }
