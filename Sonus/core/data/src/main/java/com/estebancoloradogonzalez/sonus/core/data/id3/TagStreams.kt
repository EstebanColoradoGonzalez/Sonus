package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val SYNCHSAFE_BITS = 7
private const val SYNCHSAFE_MASK = 0x7F
private const val SYNCHSAFE_BYTES = 4
private const val VERSION_4 = 4
private const val INT_BYTES = 4
private const val BYTE_MASK = 0xFF

/** The next [count] bytes, or fewer when the file ends before. */
internal fun InputStream.readUpTo(count: Int): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(count.coerceAtMost(DEFAULT_BUFFER_SIZE).coerceAtLeast(1))
    while (result.size() < count) {
        val read = read(buffer, 0, buffer.size.coerceAtMost(count - result.size()))
        if (read < 0) {
            break
        }
        result.write(buffer, 0, read)
    }
    return result.toByteArray()
}

/** Leaves the next [count] bytes behind, as far as the file reaches. */
internal fun InputStream.skipFully(count: Long) {
    var left = count
    while (left > 0) {
        val skipped = skip(left)
        when {
            skipped > 0 -> left -= skipped
            // Nothing skipped does not mean that the file ended.
            read() < 0 -> return
            else -> left--
        }
    }
}

/** A size of ID3, which only uses seven bits of each byte. */
internal fun ByteArray.synchsafeIntAt(offset: Int): Int =
    (offset until offset + SYNCHSAFE_BYTES).fold(0) { value, index ->
        value shl SYNCHSAFE_BITS or (this[index].toInt() and SYNCHSAFE_MASK)
    }

/** The number that takes [bytes] bytes, the most significant first. */
internal fun ByteArray.bigEndianAt(
    offset: Int,
    bytes: Int,
): Int =
    (offset until offset + bytes).fold(0) { value, index ->
        value shl Byte.SIZE_BITS or (this[index].toInt() and BYTE_MASK)
    }

/** Leaves behind the second header of an ID3 tag. Its size counts itself only in the last version. */
internal fun InputStream.skipExtendedHeader(version: Int) {
    val size = readUpTo(INT_BYTES).takeIf { it.size == INT_BYTES } ?: return
    val bytes = if (version == VERSION_4) size.synchsafeIntAt(0) - INT_BYTES else size.bigEndianAt(0, INT_BYTES)
    skipFully(bytes.toLong())
}
