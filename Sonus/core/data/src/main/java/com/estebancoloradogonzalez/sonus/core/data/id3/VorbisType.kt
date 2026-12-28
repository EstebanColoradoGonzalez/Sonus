package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.InputStream

private const val INT_BYTES = 4
private const val FLAC_START_BYTES = 4L
private const val BLOCK_HEADER_BYTES = 4
private const val BLOCK_SIZE_BYTES = 3
private const val LAST_BLOCK_FLAG = 0x80
private const val BLOCK_KIND_MASK = 0x7F
private const val COMMENT_BLOCK = 4
private const val IDENTIFICATION = "\u0001vorbis"
private const val COMMENT = "\u0003vorbis"

/** The type that a FLAC says, in one of the blocks before the audio. */
internal fun InputStream.readFlacType(): String? {
    skipFully(FLAC_START_BYTES)
    val comment =
        flacBlocks().firstOrNull { header ->
            val isComment = header[0].toInt() and BLOCK_KIND_MASK == COMMENT_BLOCK
            if (!isComment) {
                skipFully(header.blockBytes())
            }
            isComment
        }
    return comment?.let { BoundedInputStream(this, it.blockBytes()).readCommentType() }
}

/** The header of each block. The content of each one must be skipped before asking for the next. */
private fun InputStream.flacBlocks(): Sequence<ByteArray> =
    sequence {
        do {
            val header = readUpTo(BLOCK_HEADER_BYTES)
            val isWhole = header.size == BLOCK_HEADER_BYTES
            if (isWhole) {
                yield(header)
            }
        } while (isWhole && header[0].toInt() and LAST_BLOCK_FLAG == 0)
    }

private fun ByteArray.blockBytes(): Long = bigEndianAt(1, BLOCK_SIZE_BYTES).toLong()

/** The type that an OGG says, only if its audio is Vorbis: in any other its tags cannot be written. */
internal fun InputStream.readOggType(): String? {
    // Read until its end, so that the next packet is at hand. It is short when the audio is Vorbis.
    val identification = OggPacketInputStream(this).readUpTo(MAX_TYPE_TAG_BYTES)
    val comment = OggPacketInputStream(this).takeIf { identification.hasTextAt(0, IDENTIFICATION) }
    return comment?.takeIf { it.readUpTo(COMMENT.length).hasTextAt(0, COMMENT) }?.readCommentType()
}

/** A comment is who wrote it and a list of `NAME=value`, each text after its size. */
private fun InputStream.readCommentType(): String? {
    skipFully((readSize() ?: 0).toLong())
    val entries = readSize() ?: 0
    return generateSequence { readSize() }.take(entries).firstNotNullOfOrNull(::readTypeEntry)
}

/** The value of the next entry, or `null` when it is another one. */
private fun InputStream.readTypeEntry(bytes: Int): String? {
    if (bytes > MAX_TYPE_TAG_BYTES) {
        skipFully(bytes.toLong())
        return null
    }
    val entry = String(readUpTo(bytes), Charsets.UTF_8)
    return if (entry.startsWith("$SONUS_TYPE=", ignoreCase = true)) entry.substringAfter('=') else null
}

/** `null` when the file ends before, or is not what it seemed. */
private fun InputStream.readSize(): Int? =
    readUpTo(INT_BYTES)
        .takeIf { it.size == INT_BYTES }
        ?.reversedArray()
        ?.bigEndianAt(0, INT_BYTES)
        ?.takeIf { it >= 0 }
