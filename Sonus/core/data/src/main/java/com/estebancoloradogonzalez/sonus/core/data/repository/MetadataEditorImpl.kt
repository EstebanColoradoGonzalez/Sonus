package com.estebancoloradogonzalez.sonus.core.data.repository

import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTagEdit
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeManager
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditTransaction
import com.estebancoloradogonzalez.sonus.core.data.edit.returningEditFailures
import com.estebancoloradogonzalez.sonus.core.data.id3.Id3DataSource
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.data.local.saf.SafDataSource
import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackFileReservation
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single orchestrator of the edits (blueprint C-04, `TRG-META-01`): checks that the track can be saved, in the order of
 * US-031 RN-12, keeps the Playback Engine away from the file and leaves the writing to [TagEditTransaction].
 */
@Singleton
@Suppress("LongParameterList", "TooManyFunctions") // One collaborator and one step per check of RN-12.
class MetadataEditorImpl
    @Inject
    constructor(
        private val trackDao: TrackDao,
        private val activePlaybackDao: ActivePlaybackDao,
        private val sourceFolderDao: SourceFolderDao,
        private val transaction: TagEditTransaction,
        private val pendingTypes: PendingTypeManager,
        private val audioFiles: AudioFileDataSource,
        private val id3DataSource: Id3DataSource,
        private val safDataSource: SafDataSource,
        private val permissions: SafPermissionGateway,
        private val reservation: TrackFileReservation,
        private val libraryWriteLock: LibraryWriteLock,
        private val dispatcherProvider: DispatcherProvider,
    ) : MetadataEditor {
        /** Whether the engine already knows which files were left halfway. Only used within [libraryWriteLock]. */
        private var isEngineInformed = false

        override suspend fun load(trackId: TrackId): OperationResult<EditableTrack> =
            withContext(dispatcherProvider.io) { returningEditFailures { loadFrom(trackId) } }

        private suspend fun loadFrom(trackId: TrackId): OperationResult<EditableTrack> {
            val track = findTrack(trackId) ?: return notFound(trackId)
            val metadata = id3DataSource.readMetadata(track.uri, mimeType = "")
            val isReadable = metadata.availability == TrackAvailability.AVAILABLE
            val tags =
                if (isReadable) {
                    tagsOf(
                        title = metadata.title,
                        artist = metadata.artistName,
                        album = metadata.albumName,
                        genre = metadata.genreName,
                        trackNumber = metadata.trackNumber,
                        year = metadata.releaseYear,
                    )
                } else {
                    catalogTags(track)
                }
            val hasArtwork = if (isReadable) metadata.hasEmbeddedArtwork else track.hasEmbeddedArtwork
            val artwork = ArtworkSource(track.uri, track.fileLastModifiedMs).takeIf { hasArtwork }
            return OperationResult.Success(
                EditableTrack(trackId, tags, track.contentType, hasEditableTags(track.uri), artwork),
            )
        }

        private suspend fun findTrack(trackId: TrackId): Track? =
            trackDao.findById(trackId)?.takeIf { it.availability != TrackAvailability.MISSING }

        private suspend fun catalogTags(track: Track): Map<TagField, String> {
            val view = activePlaybackDao.trackViewById(track.id)
            return tagsOf(
                title = track.title,
                artist = view?.artistName,
                album = view?.albumName,
                genre = view?.genreName,
                trackNumber = track.trackNumber,
                year = track.releaseYear,
            )
        }

        /** Why a file cannot be read is only told when saving, so meanwhile it is taken for editable. */
        @Suppress("SwallowedException")
        private fun hasEditableTags(uri: String): Boolean =
            try {
                audioFiles.formatOf(uri) != null
            } catch (error: IOException) {
                true
            } catch (error: SecurityException) {
                true
            }

        override suspend fun isEditable(uri: String): Boolean =
            withContext(dispatcherProvider.io) { hasEditableTags(uri) }

        /** The system may cancel whoever asked for it, but a file must never be left halfway. */
        override suspend fun edit(command: MetadataCommand.EditTags): OperationResult<Unit> =
            withContext(NonCancellable + dispatcherProvider.io) {
                returningEditFailures {
                    if (findTrack(command.trackId) == null) {
                        notFound(command.trackId)
                    } else {
                        libraryWriteLock.ifFree {
                            recoverInterrupted()
                            editWhileLocked(command)
                        } ?: OperationResult.Failure(DomainError.ScanInProgress)
                    }
                }
            }

        override suspend fun editWithinTurn(command: MetadataCommand.EditTags): OperationResult<Unit> =
            withContext(NonCancellable + dispatcherProvider.io) { returningEditFailures { editWhileLocked(command) } }

        private suspend fun editWhileLocked(command: MetadataCommand.EditTags): OperationResult<Unit> {
            val track = findTrack(command.trackId) ?: return notFound(command.trackId)
            return editReserved(track, command)
        }

        override suspend fun writePendingType(trackId: TrackId): OperationResult<Unit> =
            withContext(NonCancellable + dispatcherProvider.io) {
                returningEditFailures {
                    recoverInterrupted()
                    val track = trackDao.findById(trackId)
                    val type = track?.let(pendingTypes::pendingTypeOf)
                    when {
                        track == null || type == null -> OperationResult.Success(Unit)
                        // Also while it plays: nothing is written (US-046 RN-06).
                        type == typeInFile(track.uri) -> {
                            pendingTypes.settle(trackId, type)
                            OperationResult.Success(Unit)
                        }
                        else -> editReserved(track, MetadataCommand.EditTags(trackId, emptyMap(), contentType = null))
                    }
                }
            }

        /** `null` when it cannot be read. Why is found out when writing it. */
        @Suppress("SwallowedException")
        private fun typeInFile(uri: String): ContentType? =
            try {
                audioFiles.contentTypeOf(uri)
            } catch (error: IOException) {
                null
            } catch (error: SecurityException) {
                null
            }

        private suspend fun editReserved(
            track: Track,
            command: MetadataCommand.EditTags,
        ): OperationResult<Unit> {
            if (!reservation.reserve(track.id, track.uri)) {
                return OperationResult.Failure(DomainError.TrackInUse)
            }
            return try {
                editFile(track, command)
            } finally {
                reservation.release(track.uri)
            }
        }

        private suspend fun editFile(
            track: Track,
            command: MetadataCommand.EditTags,
        ): OperationResult<Unit> {
            val treeUri = sourceFolderDao.findById(track.sourceFolderId)?.treeUri
            return when {
                treeUri == null || !permissions.hasWritePermission(treeUri) ->
                    OperationResult.Failure(DomainError.PermissionRevoked)
                safDataSource.isMissing(track.uri) -> {
                    trackDao.updateAvailability(track.id, TrackAvailability.MISSING)
                    OperationResult.Failure(DomainError.FileUnavailable)
                }
                // Its file is halfway and cannot be recovered yet: what is kept of it must not be lost.
                transaction.pending().any { it.trackId == track.id } ->
                    OperationResult.Failure(DomainError.TagWriteFailed)
                else -> {
                    val edit = PendingTagEdit(track.id, track.uri, command.contentType)
                    // A type that was waiting to be written goes with anything else (US-046 RN-05).
                    val type = command.contentType ?: pendingTypes.pendingTypeOf(track)
                    transaction.run(edit, command.tagChanges, command.artwork, type, track.sourceFolderId)
                    type?.let { pendingTypes.settle(track.id, it) }
                    OperationResult.Success(Unit)
                }
            }
        }

        override suspend fun recoverInterrupted() =
            withContext(NonCancellable + dispatcherProvider.io) {
                val pending = transaction.pending()
                val areReserved = !isEngineInformed
                if (areReserved) {
                    reservation.reserveInterrupted(pending.map { it.uri }.toSet())
                    isEngineInformed = true
                }
                pending.forEach { edit ->
                    if (areReserved || reservation.reserve(edit.trackId, edit.uri)) {
                        try {
                            recover(edit)
                        } finally {
                            reservation.release(edit.uri)
                        }
                    }
                }
            }

        /** What fails stays pending, unless there is nothing left to recover. */
        private suspend fun recover(edit: PendingTagEdit) {
            var isTrackGone = false
            val result =
                returningEditFailures {
                    val track = trackDao.findById(edit.trackId)
                    isTrackGone = track == null
                    // The file must be whole even if its track left the library.
                    transaction.recover(edit, track?.sourceFolderId ?: NO_FOLDER)
                    OperationResult.Success(Unit)
                }
            when (result) {
                is OperationResult.Success -> Unit
                is OperationResult.Failure ->
                    if (isTrackGone || safDataSource.isMissing(edit.uri)) transaction.abandon(edit)
            }
        }

        private fun notFound(trackId: TrackId) = OperationResult.Failure(DomainError.EntityNotFound(TRACK, trackId))

        private companion object {
            const val TRACK = "track"
            const val NO_FOLDER = 0L
        }
    }

/** Only the tags that are present: an absent one is never inferred (Invariant 4). */
@Suppress("LongParameterList") // One per tag.
private fun tagsOf(
    title: String?,
    artist: String?,
    album: String?,
    genre: String?,
    trackNumber: Int?,
    year: Int?,
): Map<TagField, String> =
    buildMap {
        put(TagField.TITLE, title)
        put(TagField.ARTIST, artist)
        put(TagField.ALBUM, album)
        put(TagField.GENRE, genre)
        put(TagField.TRACK_NUMBER, trackNumber?.toString())
        put(TagField.YEAR, year?.toString())
    }.mapNotNull { (field, value) -> value?.takeIf { it.isNotBlank() }?.let { field to it } }.toMap()
