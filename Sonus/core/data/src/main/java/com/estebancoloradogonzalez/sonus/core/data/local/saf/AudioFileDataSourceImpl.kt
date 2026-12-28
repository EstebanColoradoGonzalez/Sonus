package com.estebancoloradogonzalez.sonus.core.data.local.saf

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import com.estebancoloradogonzalez.sonus.core.data.id3.AudioFormat
import com.estebancoloradogonzalez.sonus.core.data.id3.detectAudioFormat
import com.estebancoloradogonzalez.sonus.core.data.id3.readSonusType
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject

/** [AudioFileDataSource] over the `ContentResolver`. */
@Suppress("TooManyFunctions") // One per thing that can be done with a file.
class AudioFileDataSourceImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : AudioFileDataSource {
        override fun formatOf(uri: String): AudioFormat? =
            open(uri, MODE_READ) { FileInputStream(it.fileDescriptor).use(::detectAudioFormat) }

        override fun contentTypeOf(uri: String): ContentType =
            open(uri, MODE_READ) { FileInputStream(it.fileDescriptor).use(::readSonusType) }

        override fun sizeOf(uri: String): Long = open(uri, MODE_READ) { it.statSize }

        override fun nameOf(uri: String): String? =
            translatingFailures {
                val columns = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                context.contentResolver.query(Uri.parse(uri), columns, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }

        override fun lastModifiedMs(uri: String): Long =
            translatingFailures {
                val columns = arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                context.contentResolver.query(Uri.parse(uri), columns, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else null
                } ?: throw IOException("The provider does not tell when the file was modified")
            }

        override fun requireWritable(uri: String) = open(uri, MODE_READ_WRITE) {}

        override fun copyTo(
            uri: String,
            target: File,
        ) = open(uri, MODE_READ) { source ->
            FileInputStream(source.fileDescriptor).use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output, BUFFER_BYTES)
                    output.fd.sync()
                }
            }
        }

        /** Shortened at the end, so that putting back the original after a failure never needs more room. */
        override fun overwrite(
            uri: String,
            source: File,
        ) = open(uri, MODE_READ_WRITE) { target ->
            FileInputStream(source).use { input ->
                FileOutputStream(target.fileDescriptor).use { output ->
                    val size = input.copyTo(output, BUFFER_BYTES)
                    output.channel.truncate(size)
                    output.fd.sync()
                }
            }
        }

        override fun delete(uri: String) =
            translatingFailures {
                if (!DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(uri))) {
                    throw IOException("The provider does not delete the file")
                }
            }

        private fun <T> open(
            uri: String,
            mode: String,
            block: (ParcelFileDescriptor) -> T,
        ): T =
            translatingFailures {
                val descriptor =
                    context.contentResolver.openFileDescriptor(Uri.parse(uri), mode)
                        ?: throw IOException("The provider does not open the file")
                descriptor.use(block)
            }

        // The provider lives in another process, and any exception of its own reaches here as it is.
        @Suppress("TooGenericExceptionCaught")
        private fun <T> translatingFailures(block: () -> T): T =
            try {
                block()
            } catch (error: SecurityException) {
                throw error
            } catch (error: RuntimeException) {
                throw IOException(error)
            }

        private companion object {
            const val MODE_READ = "r"
            const val MODE_READ_WRITE = "rw"
            const val BUFFER_BYTES = 256 * 1024
        }
    }
