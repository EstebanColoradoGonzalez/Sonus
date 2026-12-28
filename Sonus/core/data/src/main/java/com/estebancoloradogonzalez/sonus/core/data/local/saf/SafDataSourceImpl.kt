package com.estebancoloradogonzalez.sonus.core.data.local.saf

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import javax.inject.Inject

/**
 * SAF implementation of [SafDataSource] over `DocumentsContract` (ADR-003). Traverses the tree
 * iteratively (no recursion depth limit) collecting documents whose MIME type starts with `audio`.
 * Never touches `MediaStore` (AC7).
 */
class SafDataSourceImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : SafDataSource {
        override suspend fun listAudioFiles(treeUri: String): FolderListing {
            val treeRoot = Uri.parse(treeUri)
            val result = mutableListOf<DiscoveredFile>()
            val pending = ArrayDeque<String>()
            pending.addLast(DocumentsContract.getTreeDocumentId(treeRoot))
            var isComplete = true
            while (pending.isNotEmpty()) {
                currentCoroutineContext().ensureActive()
                val hasAnswered = collectChildren(treeRoot, pending.removeLast(), pending, result)
                isComplete = isComplete && hasAnswered
            }
            // The folder is asked last: a storage that was removed meanwhile may have seemed empty.
            return FolderListing(result, isComplete && presenceOf(rootOf(treeRoot)) == Presence.PRESENT)
        }

        private fun rootOf(uri: Uri): Uri =
            DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))

        /**
         * Returns whether all the children were told. Whatever was found before a failure is kept. The provider lives
         * in another process, and any exception of its own reaches here as it is.
         */
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        private fun collectChildren(
            treeRoot: Uri,
            parentDocumentId: String,
            pending: ArrayDeque<String>,
            result: MutableList<DiscoveredFile>,
        ): Boolean =
            try {
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeRoot, parentDocumentId)
                context.contentResolver.query(childrenUri, PROJECTION, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        cursor.collectChild(treeRoot, pending, result)
                    }
                    !cursor.isPartial
                } ?: false
            } catch (error: RuntimeException) {
                false
            }

        private fun Cursor.collectChild(
            treeRoot: Uri,
            pending: ArrayDeque<String>,
            result: MutableList<DiscoveredFile>,
        ) {
            val documentId = getString(INDEX_DOCUMENT_ID)
            val mimeType = getString(INDEX_MIME_TYPE).orEmpty()
            if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                pending.addLast(documentId)
            } else if (mimeType.startsWith(AUDIO_MIME_PREFIX)) {
                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeRoot, documentId)
                val stamp = readStamp()
                result.add(DiscoveredFile(fileUri.toString(), mimeType, stamp.lastModifiedMs, stamp.sizeBytes))
            }
        }

        /** The provider is still loading the rest, or could not. */
        private val Cursor.isPartial: Boolean
            get() =
                extras?.getBoolean(DocumentsContract.EXTRA_LOADING) == true ||
                    extras?.containsKey(DocumentsContract.EXTRA_ERROR) == true

        private fun Cursor.readStamp() =
            FileStamp(sizeBytes = getLong(INDEX_SIZE), lastModifiedMs = getLong(INDEX_LAST_MODIFIED))

        // The provider lives in another process, and any exception of its own reaches here as it is.
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        override suspend fun stampOf(uri: String): FileStamp? =
            try {
                context.contentResolver.query(Uri.parse(uri), PROJECTION, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.readStamp() else null
                }
            } catch (error: RuntimeException) {
                null
            }

        /** The folder is asked last: if it answers, the storage was there when the file was not found. */
        override suspend fun isMissing(uri: String): Boolean {
            val file = Uri.parse(uri)
            return presenceOf(file) == Presence.ABSENT && presenceOf(rootOf(file)) == Presence.PRESENT
        }

        // The provider lives in another process, and any exception of its own reaches here as it is.
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        private fun presenceOf(document: Uri): Presence =
            try {
                val hasRow =
                    context.contentResolver.query(document, PROJECTION, null, null, null)?.use { it.moveToFirst() }
                when (hasRow) {
                    true -> Presence.PRESENT
                    false -> Presence.ABSENT
                    // The provider did not answer.
                    null -> Presence.UNKNOWN
                }
            } catch (error: IllegalArgumentException) {
                // How the storage of the device answers when it cannot find the document within its folder.
                Presence.ABSENT
            } catch (error: RuntimeException) {
                Presence.UNKNOWN
            }

        private enum class Presence {
            PRESENT,
            ABSENT,
            UNKNOWN,
        }

        private companion object {
            const val AUDIO_MIME_PREFIX = "audio/"
            const val INDEX_DOCUMENT_ID = 0
            const val INDEX_MIME_TYPE = 1
            const val INDEX_LAST_MODIFIED = 2
            const val INDEX_SIZE = 3
            val PROJECTION =
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                    DocumentsContract.Document.COLUMN_SIZE,
                )
        }
    }
