package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeManager
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeStore
import com.estebancoloradogonzalez.sonus.core.data.edit.returningEditFailures
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackTypeRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** [TrackTypeRepository] over the library and the types that are not in their file yet (US-046). */
@Suppress("LongParameterList") // What it changes, what it remembers and what it asks about the file.
class TrackTypeRepositoryImpl
    @Inject
    constructor(
        private val trackDao: TrackDao,
        private val sourceFolderDao: SourceFolderDao,
        private val pendingTypes: PendingTypeManager,
        private val store: PendingTypeStore,
        private val metadataEditor: MetadataEditor,
        private val permissions: SafPermissionGateway,
        private val dispatcherProvider: DispatcherProvider,
    ) : TrackTypeRepository {
        override suspend fun change(
            trackId: TrackId,
            contentType: ContentType,
        ): OperationResult<Unit> =
            withContext(dispatcherProvider.io) {
                returningEditFailures {
                    val track = trackDao.findById(trackId)
                    if (track == null || track.availability == TrackAvailability.MISSING) {
                        OperationResult.Failure(DomainError.EntityNotFound(TRACK, trackId))
                    } else {
                        pendingTypes.change(trackId, contentType, metadataEditor.isEditable(track.uri))
                        OperationResult.Success(Unit)
                    }
                }
            }

        @Suppress("SwallowedException") // They are still pending, and are asked for again the next time.
        override suspend fun pendingTrackIds(): Set<TrackId> =
            withContext(dispatcherProvider.io) {
                try {
                    val (present, gone) = store.trackIds().partition { trackDao.findById(it) != null }
                    gone.forEach(store::remove)
                    present.toSet()
                } catch (error: SQLiteException) {
                    emptySet()
                }
            }

        override fun observeFileState(trackId: TrackId): Flow<TypeFileState> =
            // Asked for within the flow, because the first time it reads the disk.
            flow { emitAll(store.observe()) }
                .map { trackId in it }
                .distinctUntilChanged()
                .map { isPending ->
                    when {
                        !isPending -> TypeFileState.UP_TO_DATE
                        canWrite(trackId) -> TypeFileState.PENDING
                        else -> TypeFileState.NO_PERMISSION
                    }
                }.flowOn(dispatcherProvider.io)

        /** A permission is only said to be missing when it is known. */
        @Suppress("SwallowedException")
        private suspend fun canWrite(trackId: TrackId): Boolean =
            try {
                val folderId = trackDao.findById(trackId)?.sourceFolderId
                val treeUri = folderId?.let { sourceFolderDao.findById(it) }?.treeUri
                treeUri != null && permissions.hasWritePermission(treeUri)
            } catch (error: SQLiteException) {
                true
            }

        private companion object {
            const val TRACK = "track"
        }
    }
