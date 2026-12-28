package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.data.id3.Id3DataSource
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.data.local.saf.DiscoveredFile
import com.estebancoloradogonzalez.sonus.core.data.mapper.toScannedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import java.io.IOException
import javax.inject.Inject

/**
 * Changes a file and the catalog together or not at all (US-031 RN-06), also when the system closes the app in between
 * (Scenario 13). Failures are thrown as `IOException`, `SecurityException` or `SQLiteException`.
 */
class TagEditTransaction
    @Inject
    constructor(
        private val journal: TagEditJournal,
        private val audioFiles: AudioFileDataSource,
        private val id3DataSource: Id3DataSource,
        private val catalogSynchronizer: CatalogSynchronizer,
    ) {
        fun pending(): List<PendingTagEdit> = journal.pending()

        /**
         * Writes [changes], [artwork] and the type [writtenType] in the file of [edit], found in the folder
         * [sourceFolderId], and updates the catalog.
         */
        suspend fun run(
            edit: PendingTagEdit,
            changes: Map<TagField, String?>,
            artwork: ArtworkChange?,
            writtenType: ContentType?,
            sourceFolderId: Long,
        ) {
            closingIfItFails(edit) { journal.prepare(edit, changes, artwork, writtenType) }
            undoingIfItFails(edit) { finish(edit, sourceFolderId) }
            journal.close(edit)
        }

        /** Finishes [edit], or undoes it if it was being undone. It stays pending when it fails. */
        suspend fun recover(
            edit: PendingTagEdit,
            sourceFolderId: Long,
        ) {
            if (edit.isUndone) {
                journal.undo(edit)
            } else {
                finish(edit, sourceFolderId)
            }
            journal.close(edit)
        }

        /** Its file is gone, so there is nothing left to finish. */
        fun abandon(edit: PendingTagEdit) = journal.close(edit)

        /** The catalog takes everything that the file says, not only what was changed (RN-07). */
        private suspend fun finish(
            edit: PendingTagEdit,
            sourceFolderId: Long,
        ) {
            journal.apply(edit)
            val metadata = id3DataSource.readMetadata(edit.uri, mimeType = "")
            if (metadata.availability != TrackAvailability.AVAILABLE) {
                throw IOException("The file cannot be read after writing it")
            }
            val file = DiscoveredFile(edit.uri, mimeType = "", audioFiles.lastModifiedMs(edit.uri))
            catalogSynchronizer.applyEdit(edit.trackId, metadata.toScannedTrack(file, sourceFolderId), edit.contentType)
        }

        private inline fun closingIfItFails(
            edit: PendingTagEdit,
            prepare: () -> Unit,
        ) {
            var isPrepared = false
            try {
                prepare()
                isPrepared = true
            } finally {
                if (!isPrepared) {
                    journal.close(edit)
                }
            }
        }

        private inline fun undoingIfItFails(
            edit: PendingTagEdit,
            finish: () -> Unit,
        ) {
            var isFinished = false
            try {
                finish()
                isFinished = true
            } finally {
                if (!isFinished) {
                    undo(edit)
                }
            }
        }

        /** If the original cannot be put back now, the edit stays pending and it is tried again later. */
        @Suppress("SwallowedException") // The failure that matters is the one that brought here.
        private fun undo(edit: PendingTagEdit) {
            try {
                journal.undo(edit)
                journal.close(edit)
            } catch (error: IOException) {
                return
            } catch (error: SecurityException) {
                return
            }
        }
    }
