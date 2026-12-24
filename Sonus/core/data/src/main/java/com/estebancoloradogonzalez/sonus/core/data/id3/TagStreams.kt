package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val SYNCHSAFE_BITS = 7
private const val SYNCHSAFE_MASK = 0x7F
private const val SYNCHSAFE_BYTES = 4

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
