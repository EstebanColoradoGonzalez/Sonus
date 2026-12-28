package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.BufferedInputStream
import java.io.InputStream
import java.nio.charset.Charset

private const val HEADER_BYTES = 10
private const val VERSION_OFFSET = 3
private const val VERSION_2 = 2
private const val VERSION_4 = 4
private const val FLAGS_OFFSET = 5
private const val UNSYNCHRONISED_FLAG = 0x80
private const val EXTENDED_HEADER_FLAG = 0x40
private const val TAG_SIZE_OFFSET = 6
private const val INT_BYTES = 4
private const val ID_BYTES = 4
private const val OLD_ID_BYTES = 3
private const val OLD_HEADER_BYTES = 6
private const val FRAME_FORMAT_OFFSET = 9
private const val FRAME_UNSYNCHRONISED_FLAG = 0x02
private const val FRAME_LENGTH_FLAG = 0x01
private const val ENCODING_UTF_16 = 1
private const val ENCODING_UTF_16_BE = 2
private const val ENCODING_UTF_8 = 3
private const val UTF_16_BYTES = 2
private const val BYTE_ORDER_MARK = '\uFEFF'
private const val END_OF_TEXT = '\u0000'

/** The frame of the texts that each application names as it likes. */
private const val USER_TEXT = "TXXX"
private const val OLD_USER_TEXT = "TXX"

/** Leaves behind the ID3v2 tags that the file starts with, and gives the type that each one says, if any. */
internal fun BufferedInputStream.readId3Types(): List<String> {
    val types = mutableListOf<String>()
    while (true) {
        mark(HEADER_BYTES)
        val header = readUpTo(HEADER_BYTES)
        if (header.size < HEADER_BYTES || !header.hasTextAt(0, "ID3")) {
            reset()
            return types
        }
        val tag = BoundedInputStream(this, header.synchsafeIntAt(TAG_SIZE_OFFSET).toLong())
        tag.readType(header)?.let(types::add)
        tag.skipRest()
    }
}

private fun InputStream.readType(header: ByteArray): String? {
    val version = header[VERSION_OFFSET].toInt()
    val hasFlag = { flag: Int -> header[FLAGS_OFFSET].toInt() and flag != 0 }
    // In the last version each frame tells it.
    val frames = if (hasFlag(UNSYNCHRONISED_FLAG) && version != VERSION_4) SynchronisedInputStream(this) else this
    if (hasFlag(EXTENDED_HEADER_FLAG) && version != VERSION_2) {
        frames.skipExtendedHeader(version)
    }
    return if (version in VERSION_2..VERSION_4) {
        generateSequence { frames.readFrame(version) }.firstNotNullOfOrNull { it.sonusType() }
    } else {
        null
    }
}

/** What the next frame says if an application named it, or empty if not. It is `null` after the last one. */
private fun InputStream.readFrame(version: Int): ByteArray? {
    val isOld = version == VERSION_2
    val headerBytes = if (isOld) OLD_HEADER_BYTES else HEADER_BYTES
    val header = readUpTo(headerBytes)
    val size =
        when {
            header.size < headerBytes -> 0
            isOld -> header.bigEndianAt(OLD_ID_BYTES, OLD_ID_BYTES)
            version == VERSION_4 -> header.synchsafeIntAt(ID_BYTES)
            else -> header.bigEndianAt(ID_BYTES, INT_BYTES)
        }
    // The padding after the last frame is made of zeros.
    if (size <= 0) {
        return null
    }
    val isUserText = header.hasTextAt(0, if (isOld) OLD_USER_TEXT else USER_TEXT)
    return if (isUserText && size <= MAX_TYPE_TAG_BYTES) {
        val format = if (isOld) 0 else header[FRAME_FORMAT_OFFSET].toInt()
        readUpTo(size).plain(version, format)
    } else {
        skipFully(size.toLong())
        ByteArray(0)
    }
}

/** The content without what the flags of its frame add to it, or empty when it is compressed or encrypted. */
private fun ByteArray.plain(
    version: Int,
    format: Int,
): ByteArray {
    val known = if (version == VERSION_4) FRAME_UNSYNCHRONISED_FLAG or FRAME_LENGTH_FLAG else 0
    if (format and known.inv() != 0) {
        return ByteArray(0)
    }
    val text = if (format and FRAME_LENGTH_FLAG != 0) drop(INT_BYTES).toByteArray() else this
    return if (format and FRAME_UNSYNCHRONISED_FLAG != 0) {
        SynchronisedInputStream(text.inputStream()).readBytes()
    } else {
        text
    }
}

/** The value that goes after the name, both in the alphabet that the first byte tells. */
private fun ByteArray.sonusType(): String? {
    val charset = firstOrNull()?.toInt().toCharset()
    val texts = drop(1).toByteArray()
    val nameBytes = texts.endOfText(if (charset in WIDE_CHARSETS) UTF_16_BYTES else 1) ?: return null
    val name = String(texts, 0, nameBytes.first, charset).trim(BYTE_ORDER_MARK)
    val value = String(texts, nameBytes.last, texts.size - nameBytes.last, charset).trim(BYTE_ORDER_MARK)
    return value.substringBefore(END_OF_TEXT).takeIf { name.equals(SONUS_TYPE, ignoreCase = true) }
}

private val WIDE_CHARSETS = listOf(Charsets.UTF_16, Charsets.UTF_16BE)

/** From where the first text ends to where the next one starts, with characters of [width] bytes. */
private fun ByteArray.endOfText(width: Int): IntRange? =
    (0..size - width step width)
        .firstOrNull { start -> (start until start + width).all { this[it] == 0.toByte() } }
        ?.let { it..it + width }

private fun Int?.toCharset(): Charset =
    when (this) {
        ENCODING_UTF_16 -> Charsets.UTF_16
        ENCODING_UTF_16_BE -> Charsets.UTF_16BE
        ENCODING_UTF_8 -> Charsets.UTF_8
        else -> Charsets.ISO_8859_1
    }
