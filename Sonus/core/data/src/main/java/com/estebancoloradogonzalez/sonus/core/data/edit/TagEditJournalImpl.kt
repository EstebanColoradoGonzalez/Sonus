package com.estebancoloradogonzalez.sonus.core.data.edit

import android.content.Context
import android.net.Uri
import com.estebancoloradogonzalez.sonus.core.data.id3.Id3DataSource
import com.estebancoloradogonzalez.sonus.core.data.id3.TagWriterDataSource
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlin.math.abs

/** [TagEditJournal] with a private folder per track, out of the backups of the system. */
class TagEditJournalImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val audioFiles: AudioFileDataSource,
        private val tagWriter: TagWriterDataSource,
        private val id3DataSource: Id3DataSource,
    ) : TagEditJournal {
        private val root: File
            get() = File(context.noBackupFilesDir, ROOT)

        override fun pending(): List<PendingTagEdit> =
            root.listFiles().orEmpty().mapNotNull { folder ->
                val edit = readRecord(folder)
                if (edit == null) {
                    folder.deleteRecursively()
                }
                edit
            }

        override fun prepare(
            edit: PendingTagEdit,
            changes: Map<TagField, String?>,
            artwork: ArtworkChange?,
            writtenType: ContentType?,
        ) {
            val folder = folderOf(edit)
            folder.deleteRecursively()
            if (!folder.mkdirs()) {
                throw IOException("The folder of the copies cannot be created")
            }
            audioFiles.requireWritable(edit.uri)
            val format = audioFiles.formatOf(edit.uri) ?: throw IOException("The format does not admit tags")
            if (folder.usableSpace < audioFiles.sizeOf(edit.uri) * COPIES + MARGIN_BYTES) {
                throw StorageFullException()
            }
            val original = File(folder, ORIGINAL)
            audioFiles.copyTo(edit.uri, original)
            // The library decides how to write by the extension.
            val draft = File(folder, "$DRAFT.${format.name.lowercase()}")
            original.copyTo(draft)
            tagWriter.write(draft, format, changes, artwork, writtenType)
            requireGoodCopy(original, draft, artwork, writtenType)
            sync(draft)
            if (!draft.renameTo(File(folder, EDITED))) {
                throw IOException("The edited copy cannot be kept")
            }
            writeRecord(edit)
        }

        override fun apply(edit: PendingTagEdit) = audioFiles.overwrite(edit.uri, File(folderOf(edit), EDITED))

        @Suppress("SwallowedException")
        override fun undo(edit: PendingTagEdit) {
            try {
                writeRecord(edit.copy(isUndone = true))
            } catch (error: IOException) {
                // Without room for it, putting the original back right now matters more than remembering it.
            }
            audioFiles.overwrite(edit.uri, File(folderOf(edit), ORIGINAL))
        }

        /** The record goes first: without it, whatever is left is only waste. */
        override fun close(edit: PendingTagEdit) {
            File(folderOf(edit), RECORD).delete()
            folderOf(edit).deleteRecursively()
        }

        /**
         * A file that the platform can no longer read, or that lasts something else, must not replace the original. Nor
         * may one where the platform does not see the change of [artwork] (US-043 RN-07), or that does not say
         * [writtenType] (US-046).
         */
        private fun requireGoodCopy(
            original: File,
            edited: File,
            artwork: ArtworkChange?,
            writtenType: ContentType?,
        ) {
            val before = id3DataSource.readMetadata(Uri.fromFile(original).toString(), mimeType = "")
            val after = id3DataSource.readMetadata(Uri.fromFile(edited).toString(), mimeType = "")
            val isReadable = after.availability == TrackAvailability.AVAILABLE
            val isSameAudio = abs(after.durationMs - before.durationMs) <= DURATION_TOLERANCE_MS
            val isArtworkChanged = artwork == null || after.hasEmbeddedArtwork == (artwork is ArtworkChange.Replace)
            val isTypeWritten = writtenType == null || after.contentType == writtenType
            val isGood = isReadable && isSameAudio && isArtworkChanged && isTypeWritten
            if (!isGood) {
                throw IOException("The edited copy is not as good as the original")
            }
        }

        private fun folderOf(edit: PendingTagEdit): File = File(root, edit.trackId.toString())

        /** Written apart and renamed, so it is never seen halfway. */
        private fun writeRecord(edit: PendingTagEdit) {
            val folder = folderOf(edit)
            val draft = File(folder, "$RECORD.$DRAFT")
            FileOutputStream(draft).use { file ->
                DataOutputStream(file).run {
                    writeUTF(edit.uri)
                    writeUTF(edit.contentType?.name.orEmpty())
                    writeBoolean(edit.isUndone)
                    flush()
                }
                file.fd.sync()
            }
            if (!draft.renameTo(File(folder, RECORD))) {
                throw IOException("The edit cannot be registered")
            }
        }

        @Suppress("SwallowedException")
        private fun readRecord(folder: File): PendingTagEdit? {
            val trackId = folder.name.toLongOrNull() ?: return null
            return try {
                DataInputStream(File(folder, RECORD).inputStream()).use { record ->
                    PendingTagEdit(
                        trackId = trackId,
                        uri = record.readUTF(),
                        contentType = record.readUTF().ifEmpty { null }?.let(ContentType::valueOf),
                        isUndone = record.readBoolean(),
                    )
                }
            } catch (error: IOException) {
                // It was never registered, so its file was not touched.
                null
            }
        }

        private fun sync(file: File) = FileOutputStream(file, true).use { it.fd.sync() }

        private companion object {
            const val ROOT = "tag_edits"
            const val ORIGINAL = "original"
            const val EDITED = "edited"
            const val RECORD = "record"
            const val DRAFT = "draft"
            const val COPIES = 2

            /** For the larger tag, and for what writing it needs. */
            const val MARGIN_BYTES = 4L * 1024 * 1024

            /** The length of some files is only an estimate that depends on their size. */
            const val DURATION_TOLERANCE_MS = 500L
        }
    }
