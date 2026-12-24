package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.InputStream
import java.nio.charset.Charset

internal const val ID3_TITLE = "TIT2"
internal const val ID3_ARTIST = "TPE1"
internal const val ID3_ALBUM = "TALB"
internal const val ID3_GENRE = "TCON"

/** The date in ID3v2.4. */
internal const val ID3_DATE = "TDRC"

private val WANTED = setOf(ID3_TITLE, ID3_ARTIST, ID3_ALBUM, ID3_GENRE, ID3_DATE)
private const val HEADER_BYTES = 10
private const val VERSION_OFFSET = 3
private const val VERSION_3 = 3
private const val VERSION_4 = 4
private const val FLAGS_OFFSET = 5
private const val UNSYNCHRONISED_FLAG = 0x80
private const val EXTENDED_HEADER_FLAG = 0x40
private const val TAG_SIZE_OFFSET = 6
private const val ID_BYTES = 4
private const val INT_BYTES = 4
private const val FRAME_FORMAT_OFFSET = 9
private const val MAX_TEXT_BYTES = 64 * 1024
private const val BITS_PER_BYTE = 8
private const val BYTE_MASK = 0xFF
private const val ASCII_END = 128
private const val ENCODING_UTF_16 = 1
private const val ENCODING_UTF_16_BE = 2
private const val ENCODING_UTF_8 = 3

/**
 * The texts of the ID3v2 tag that [input] starts with, by the name of their frame. The platform guesses the alphabet of
 * an MP3 even when the tag tells it, and takes "Ál" for a Chinese character; nor does it know [ID3_DATE]. A text whose
 * alphabet the tag does not tell is left out, unless it is ASCII.
 */
internal fun readId3Texts(input: InputStream): Map<String, String> {
    val header = input.readUpTo(HEADER_BYTES)
    if (header.size < HEADER_BYTES || !header.isReadable()) {
        return emptyMap()
    }
    val version = header[VERSION_OFFSET].toInt()
    if (header[FLAGS_OFFSET].toInt() and EXTENDED_HEADER_FLAG != 0) {
        input.skipExtendedHeader(version)
    }
    return input.readTexts(version, header.synchsafeIntAt(TAG_SIZE_OFFSET))
}

/** In the last version, being unsynchronised is told by each frame. */
private fun ByteArray.isReadable(): Boolean {
    val isUnsynchronised = this[FLAGS_OFFSET].toInt() and UNSYNCHRONISED_FLAG != 0
    val version = this[VERSION_OFFSET].toInt()
    return hasTextAt(0, "ID3") && (version == VERSION_4 || version == VERSION_3 && !isUnsynchronised)
}

/** Its size counts itself only in the last version. */
private fun InputStream.skipExtendedHeader(version: Int) {
    val size = readUpTo(INT_BYTES).takeIf { it.size == INT_BYTES } ?: return
    skipFully(if (version == VERSION_4) size.synchsafeIntAt(0) - INT_BYTES.toLong() else size.intAt(0).toLong())
}

private fun InputStream.readTexts(
    version: Int,
    tagBytes: Int,
): Map<String, String> {
    val texts = mutableMapOf<String, String>()
    var left = tagBytes.toLong()
    while (left > HEADER_BYTES) {
        val frame = readUpTo(HEADER_BYTES)
        val size = if (frame.size == HEADER_BYTES) frame.frameSize(version) else 0
        // The padding after the last frame is made of zeros.
        if (size <= 0 || size > left) {
            break
        }
        val id = String(frame, 0, ID_BYTES, Charsets.ISO_8859_1)
        // Any flag means that the content is not the plain text.
        if (id in WANTED && frame[FRAME_FORMAT_OFFSET].toInt() == 0 && size <= MAX_TEXT_BYTES) {
            readUpTo(size).decodeText()?.let { texts[id] = it }
        } else {
            skipFully(size.toLong())
        }
        left -= HEADER_BYTES + size
    }
    return texts
}

private fun ByteArray.frameSize(version: Int): Int =
    if (version == VERSION_4) synchsafeIntAt(ID_BYTES) else intAt(ID_BYTES)

/** The first value, because the text may have several or end with a zero. */
private fun ByteArray.decodeText(): String? {
    val charset = (firstOrNull() ?: return null).toInt().charset()
    val text = String(this, 1, size - 1, charset ?: Charsets.ISO_8859_1).trimStart('\uFEFF').substringBefore('\u0000')
    return text.trim().takeIf { it.isNotEmpty() && (charset != null || it.isAscii()) }
}

private fun Int.charset(): Charset? =
    when (this) {
        ENCODING_UTF_16 -> Charsets.UTF_16
        ENCODING_UTF_16_BE -> Charsets.UTF_16BE
        ENCODING_UTF_8 -> Charsets.UTF_8
        else -> null
    }

internal fun String.isAscii(): Boolean = all { it.code < ASCII_END }

private fun ByteArray.intAt(offset: Int): Int =
    (offset until offset + INT_BYTES).fold(0) { value, index ->
        value shl BITS_PER_BYTE or (this[index].toInt() and BYTE_MASK)
    }
