package com.estebancoloradogonzalez.sonus.core.data.id3

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import java.io.BufferedInputStream
import java.io.InputStream

/** The tag of the file that keeps the type of a track (US-046). Only Sonus uses it. */
internal const val SONUS_TYPE = "SONUS_TYPE"

/** Who is said to define [SONUS_TYPE] in an M4A, like most of the tags of its kind. */
internal const val MP4_TAG_OWNER = "com.apple.iTunes"

private const val START_BYTES = 8
private const val MP4_KIND_OFFSET = 4

/** A longer value cannot be a type. */
internal const val MAX_TYPE_TAG_BYTES = 1024

/** What is written in the file. An undefined type is not written: it is the absence of the tag (US-046 RN-02). */
internal val ContentType.tagValue: String?
    get() =
        when (this) {
            ContentType.MUSIC -> "music"
            ContentType.PODCAST -> "podcast"
            ContentType.UNKNOWN -> null
        }

/**
 * The type kept in the file that starts with [input], or [ContentType.UNKNOWN] when it says none or another thing. It
 * is never inferred from other tags (US-046 RN-03). The audio is skipped, not read, because a scan reads every file.
 */
internal fun readSonusType(input: InputStream): ContentType {
    val file = BufferedInputStream(input)
    val id3Value = file.readId3Types().firstOrNull()
    file.mark(START_BYTES)
    val start = file.readUpTo(START_BYTES)
    file.reset()
    val value =
        when {
            start.hasTextAt(0, "fLaC") -> file.readFlacType()
            start.hasTextAt(0, "OggS") -> file.readOggType()
            start.hasTextAt(MP4_KIND_OFFSET, "ftyp") -> file.readMp4Type()
            else -> id3Value
        }
    return ContentType.entries.firstOrNull { it.tagValue != null && it.tagValue.equals(value, ignoreCase = true) }
        ?: ContentType.UNKNOWN
}
