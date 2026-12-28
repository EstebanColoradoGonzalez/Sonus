package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.InputStream

/**
 * The packet that starts with the next page of [input], an OGG file, which may take several of them. The rest of the
 * page where it ends stays unread.
 */
internal class OggPacketInputStream(
    private val input: InputStream,
) : InputStream() {
    /** Of the packet, in the current page. */
    private var left = 0
    private var hasMorePages = true

    override fun read(): Int = if (prepare()) input.read().also { left-- } else END

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        if (!prepare()) {
            return END
        }
        val count = input.read(buffer, offset, length.coerceAtMost(left))
        left -= count.coerceAtLeast(0)
        return count
    }

    /** Returns `false` when the packet is over. */
    private fun prepare(): Boolean {
        while (left == 0 && hasMorePages) {
            openPage()
        }
        return left > 0
    }

    /** A page says how long the parts of its packets are, and only the last part of a packet is not full. */
    private fun openPage() {
        val header = input.readUpTo(PAGE_HEADER_BYTES)
        if (header.size < PAGE_HEADER_BYTES || !header.hasTextAt(0, "OggS")) {
            hasMorePages = false
            return
        }
        val parts = input.readUpTo(header.last().toInt() and BYTE_MASK).map { it.toInt() and BYTE_MASK }
        val full = parts.takeWhile { it == FULL_PART_BYTES }
        hasMorePages = full.size == parts.size
        left = full.sum() + (parts.getOrNull(full.size) ?: 0)
    }

    private companion object {
        const val END = -1
        const val PAGE_HEADER_BYTES = 27
        const val BYTE_MASK = 0xFF
        const val FULL_PART_BYTES = 255
    }
}
