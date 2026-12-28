package com.estebancoloradogonzalez.sonus.core.data.local.saf

import com.estebancoloradogonzalez.sonus.core.data.id3.AudioFormat
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import java.io.File

/**
 * The content of one audio file over SAF (ADR-003). Whatever fails is thrown as `IOException`, or `SecurityException`
 * when the permission was lost, and translated at the border.
 */
interface AudioFileDataSource {
    /** The format of the file at [uri] by its content, or `null` when its tags cannot be written (US-031 RN-14). */
    fun formatOf(uri: String): AudioFormat?

    /** The type kept in the file at [uri], or `UNKNOWN` when it says none (US-046). */
    fun contentTypeOf(uri: String): ContentType

    fun sizeOf(uri: String): Long

    /** The name of the file with its extension, or `null` when the provider does not tell it. */
    fun nameOf(uri: String): String?

    /** When the file was modified for the last time, as the scan will see it. */
    fun lastModifiedMs(uri: String): Long

    /** Fails when the file at [uri] cannot be written, without changing it. */
    fun requireWritable(uri: String)

    /** Copies the file at [uri] to [target], and returns once it is safe on the disk. */
    fun copyTo(
        uri: String,
        target: File,
    )

    /**
     * Writes the content of [source] over the file at [uri], which is still the same document, and returns once it is
     * safe on the disk. It is not atomic: if it fails, the file is left halfway.
     */
    fun overwrite(
        uri: String,
        source: File,
    )

    /** Deletes the file at [uri] for good. */
    fun delete(uri: String)
}
