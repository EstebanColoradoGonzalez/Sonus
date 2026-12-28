package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.InputStream

/** The next [left] bytes of [input], which goes on after them once [skipRest] is called. */
internal class BoundedInputStream(
    private val input: InputStream,
    private var left: Long,
) : InputStream() {
    override fun read(): Int {
        val byte = if (left > 0) input.read() else END
        if (byte != END) {
            left--
        }
        return byte
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        val count = if (left > 0) input.read(buffer, offset, length.toLong().coerceAtMost(left).toInt()) else END
        left -= count.coerceAtLeast(0)
        return count
    }

    /** What the file skips by itself is not read. */
    override fun skip(count: Long): Long = input.skip(count.coerceAtMost(left)).also { left -= it }

    fun skipRest() {
        input.skipFully(left)
        left = 0
    }

    private companion object {
        const val END = -1
    }
}
