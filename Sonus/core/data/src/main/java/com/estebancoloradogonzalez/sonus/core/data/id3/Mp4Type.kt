package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.InputStream

private const val INT_BYTES = 4
private const val LONG_BYTES = 8
private const val BOX_HEADER_BYTES = 8L

/** What the content of a box that may change with time starts with. */
private const val VERSION_BYTES = 4L

/** Before the text of a value go what kind it is and its language. */
private const val VALUE_START = 8
private const val SIZE_IN_LONG = 1L
private const val SIZE_TO_THE_END = 0L
private const val UNSIGNED_INT = 0xFFFFFFFFL
private const val UNSIGNED_BYTE = 0xFFL

/** A part of an MP4 file, with the bytes it has after its header. */
private class Box(
    val name: String,
    val contentBytes: Long,
    val totalBytes: Long,
)

/** The type that an M4A says. Its tags may be after all the audio. */
internal fun InputStream.readMp4Type(): String? {
    val tags =
        enterBox("moov", Long.MAX_VALUE)
            ?.let { enterBox("udta", it) }
            ?.let { enterBox("meta", it) }
            ?.let {
                skipFully(VERSION_BYTES)
                enterBox("ilst", it - VERSION_BYTES)
            }
    return tags?.let(::boxes)?.firstNotNullOfOrNull { tag ->
        if (tag.name == "----" && tag.contentBytes <= MAX_TYPE_TAG_BYTES) {
            readUpTo(tag.contentBytes.toInt()).sonusType()
        } else {
            skipFully(tag.contentBytes)
            null
        }
    }
}

/** Goes into the first box called [name] of the next [limit] bytes, and tells how many it has. */
private fun InputStream.enterBox(
    name: String,
    limit: Long,
): Long? =
    boxes(limit)
        .firstOrNull { box ->
            val isFound = box.name == name
            if (!isFound) {
                skipFully(box.contentBytes)
            }
            isFound
        }?.contentBytes

/** The boxes of the next [limit] bytes. The content of each one must be read or skipped before asking for the next. */
private fun InputStream.boxes(limit: Long): Sequence<Box> =
    sequence {
        var left = limit
        while (true) {
            val box = readBox(left) ?: break
            yield(box)
            left -= box.totalBytes
        }
    }

/** The header of the next box, or `null` when none fits in [limit] bytes. */
private fun InputStream.readBox(limit: Long): Box? {
    val header = if (limit < BOX_HEADER_BYTES) ByteArray(0) else readUpTo(BOX_HEADER_BYTES.toInt())
    if (header.size < BOX_HEADER_BYTES) {
        return null
    }
    var headerBytes = BOX_HEADER_BYTES
    var totalBytes = header.bigEndianAt(0, INT_BYTES).toLong() and UNSIGNED_INT
    if (totalBytes == SIZE_IN_LONG) {
        val size = readUpTo(LONG_BYTES)
        headerBytes += LONG_BYTES
        totalBytes = size.fold(0L) { value, byte -> value shl Byte.SIZE_BITS or (byte.toLong() and UNSIGNED_BYTE) }
    } else if (totalBytes == SIZE_TO_THE_END) {
        totalBytes = limit
    }
    return Box(String(header, INT_BYTES, INT_BYTES, Charsets.ISO_8859_1), totalBytes - headerBytes, totalBytes)
        .takeIf { totalBytes in headerBytes..limit }
}

/** A tag named by an application: who defines it, its name and its value, each one in its box. */
private fun ByteArray.sonusType(): String? {
    val input = inputStream()
    val parts =
        generateSequence { input.readBox(input.available().toLong()) }
            .associate { it.name to input.readUpTo(it.contentBytes.toInt()) }
    val isType =
        parts["mean"].textAt(VERSION_BYTES.toInt()) == MP4_TAG_OWNER &&
            parts["name"].textAt(VERSION_BYTES.toInt()) == SONUS_TYPE
    return if (isType) parts["data"].textAt(VALUE_START) else null
}

private fun ByteArray?.textAt(offset: Int): String? =
    this?.takeIf { it.size >= offset }?.let { String(it, offset, it.size - offset, Charsets.UTF_8) }
