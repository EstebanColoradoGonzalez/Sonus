package com.estebancoloradogonzalez.sonus.core.data.id3

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class Id3TextsTest {
    private fun bytes(vararg values: Int) = values.map { it.toByte() }.toByteArray()

    private fun size(value: Int) = bytes(0, 0, value shr 7, value and 0x7F)

    private fun plainSize(value: Int) = bytes(0, 0, value shr 8, value and 0xFF)

    private fun frame(
        id: String,
        content: ByteArray,
        flags: Int = 0,
    ) = id.toByteArray() + size(content.size) + bytes(0, flags) + content

    private fun tag(
        frames: ByteArray,
        version: Int = 4,
        flags: Int = 0,
    ) = "ID3".toByteArray() + bytes(version, 0, flags) + size(frames.size) + frames

    private fun utf8(text: String) = bytes(3) + text.toByteArray()

    private fun read(file: ByteArray) = readId3Texts(file.inputStream())

    @Test
    fun `reads each text when the tag tells its alphabet`() {
        // Arrange
        val littleEndian = bytes(1, 0xFF, 0xFE) + "Álbum".toByteArray(Charsets.UTF_16LE) + bytes(0, 0)
        val bigEndian = bytes(2) + "Rós".toByteArray(Charsets.UTF_16BE)
        val file = tag(frame(ID3_ALBUM, littleEndian) + frame(ID3_ARTIST, bigEndian) + frame(ID3_TITLE, utf8("Ñu")))

        // Act
        val texts = read(file)

        // Assert
        assertThat(texts).containsExactly(ID3_ALBUM, "Álbum", ID3_ARTIST, "Rós", ID3_TITLE, "Ñu")
    }

    @Test
    fun `leaves out a text when its alphabet is unknown, unless it is ASCII`() {
        // Arrange
        val accented = bytes(0) + "Álbum".toByteArray(Charsets.ISO_8859_1)
        val file = tag(frame(ID3_ALBUM, accented) + frame(ID3_DATE, bytes(0) + "1994-05-03".toByteArray()))

        // Act
        val texts = read(file)

        // Assert
        assertThat(texts).containsExactly(ID3_DATE, "1994-05-03")
    }

    @Test
    fun `reads a long frame when the version is the third`() {
        // Arrange
        val other = "APIC".toByteArray() + plainSize(300) + bytes(0, 0) + ByteArray(300)
        val title = utf8("Ñu")
        val frames = other + ID3_TITLE.toByteArray() + plainSize(title.size) + bytes(0, 0) + title

        // Act
        val texts = read(tag(frames, version = 3))

        // Assert
        assertThat(texts).containsExactly(ID3_TITLE, "Ñu")
    }

    @Test
    fun `takes only the first value when there are several`() {
        // Arrange
        val file = tag(frame(ID3_ARTIST, utf8("Uno\u0000Dos")))

        // Act
        val texts = read(file)

        // Assert
        assertThat(texts).containsExactly(ID3_ARTIST, "Uno")
    }

    @Test
    fun `finds the texts when there is an extended header`() {
        // Arrange
        val last = tag(size(6) + bytes(1, 0) + frame(ID3_TITLE, utf8("Ñu")), flags = 0x40)
        val third = tag(plainSize(6) + ByteArray(6) + frame(ID3_TITLE, utf8("Ñu")), version = 3, flags = 0x40)

        // Act
        val texts = listOf(last, third).map(::read)

        // Assert
        assertThat(texts).containsExactly(mapOf(ID3_TITLE to "Ñu"), mapOf(ID3_TITLE to "Ñu"))
    }

    @Test
    fun `finds nothing when the text is not plain or the tag is not known`() {
        // Arrange
        val title = frame(ID3_TITLE, utf8("Ñu"))
        val compressed = tag(frame(ID3_TITLE, utf8("Ñu"), flags = 8))
        val unsynchronised = tag(title, version = 3, flags = 0x80)
        val files = listOf(compressed, unsynchronised, tag(title, version = 2), tag(title).copyOf(14), ByteArray(0))

        // Act
        val texts = files.map(::read)

        // Assert
        assertThat(texts.toSet()).containsExactly(emptyMap<String, String>())
    }
}
