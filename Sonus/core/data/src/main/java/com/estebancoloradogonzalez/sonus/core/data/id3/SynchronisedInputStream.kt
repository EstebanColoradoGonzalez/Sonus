package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.InputStream

/** [input] without the zeros that an unsynchronised ID3 tag adds after each `FF`, so that it never looks like audio. */
internal class SynchronisedInputStream(
    private val input: InputStream,
) : InputStream() {
    private var isAfterMark = false

    override fun read(): Int {
        val byte = input.read()
        val next = if (isAfterMark && byte == 0) input.read() else byte
        isAfterMark = next == MARK
        return next
    }

    private companion object {
        const val MARK = 0xFF
    }
}
