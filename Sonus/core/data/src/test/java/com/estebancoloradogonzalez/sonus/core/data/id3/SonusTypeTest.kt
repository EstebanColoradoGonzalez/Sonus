package com.estebancoloradogonzalez.sonus.core.data.id3

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset

/** [readSonusType] over files built byte by byte (US-046). */
class SonusTypeTest {
    private fun typeOf(vararg parts: ByteArray): ContentType = readSonusType(join(*parts).inputStream())

    private fun join(vararg parts: ByteArray): ByteArray =
        ByteArrayOutputStream().apply { parts.forEach(::write) }.toByteArray()

    private fun ascii(text: String) = text.toByteArray(Charsets.ISO_8859_1)

    private fun int(value: Int) = ByteBuffer.allocate(4).putInt(value).array()

    private fun littleInt(value: Int) = int(value).reversedArray()

    private fun synchsafe(value: Int) = listOf(21, 14, 7, 0).map { (value shr it and 0x7F).toByte() }.toByteArray()

    @Nested
    inner class Mp3 {
        private val audio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00)

        private fun tag(
            version: Int,
            vararg frames: ByteArray,
            flags: Int = 0,
        ): ByteArray {
            val content = join(*frames, ByteArray(20))
            val start = byteArrayOf(version.toByte(), 0, flags.toByte())
            return join(ascii("ID3"), start, synchsafe(content.size), content)
        }

        private fun frame(
            version: Int,
            id: String,
            content: ByteArray,
            format: Int = 0,
        ): ByteArray =
            when (version) {
                2 -> join(ascii(id), int(content.size).copyOfRange(1, 4), content)
                3 -> join(ascii(id), int(content.size), byteArrayOf(0, format.toByte()), content)
                else -> join(ascii(id), synchsafe(content.size), byteArrayOf(0, format.toByte()), content)
            }

        private fun text(
            name: String,
            value: String,
        ) = join(byteArrayOf(0), ascii(name), byteArrayOf(0), ascii(value))

        @Test
        fun `reads the type when the tag is of any version`() {
            // Arrange
            val content = text("SONUS_TYPE", "podcast")
            val other = text("OTHER", "music")
            val files =
                listOf(2 to "TXX", 3 to "TXXX", 4 to "TXXX").map { (version, id) ->
                    tag(version, frame(version, id, other), frame(version, id, content))
                }

            // Act
            val types = files.map { typeOf(it, audio) }

            // Assert
            assertThat(types).containsExactly(ContentType.PODCAST, ContentType.PODCAST, ContentType.PODCAST)
        }

        @Test
        fun `reads the type when the images before it are large`() {
            // Arrange
            val image = frame(3, "APIC", ByteArray(300_000) { 1 })

            // Act
            val type = typeOf(tag(3, image, frame(3, "TXXX", text("SONUS_TYPE", "music"))), audio)

            // Assert
            assertThat(type).isEqualTo(ContentType.MUSIC)
        }

        @Test
        fun `reads the type when it is in any alphabet of the tag`() {
            // Arrange
            val wide = { charset: Charset, code: Int ->
                val zero = byteArrayOf(0, 0)
                join(byteArrayOf(code.toByte()), "SONUS_TYPE".toByteArray(charset), zero, "music".toByteArray(charset))
            }
            val contents = listOf(wide(Charsets.UTF_16, 1), wide(Charsets.UTF_16BE, 2))

            // Act
            val types = contents.map { typeOf(tag(4, frame(4, "TXXX", it)), audio) }

            // Assert
            assertThat(types).containsExactly(ContentType.MUSIC, ContentType.MUSIC)
        }

        @Test
        fun `reads the type when the tag is unsynchronised`() {
            // Arrange — a zero after each FF of a UTF-16 text, in the whole tag and only in its frame
            val mark = byteArrayOf(0xFF.toByte(), 0, 0xFE.toByte())
            val name = "SONUS_TYPE".toByteArray(Charsets.UTF_16LE)
            val value = "music".toByteArray(Charsets.UTF_16LE)
            val stored = join(byteArrayOf(1), mark, name, byteArrayOf(0, 0), mark, value)
            val old = join(ascii("TXXX"), int(stored.size - 2), byteArrayOf(0, 0), stored)
            val new = frame(4, "TXXX", join(synchsafe(stored.size - 2), stored), format = 3)

            // Act
            val types = listOf(typeOf(tag(3, old, flags = 0x80), audio), typeOf(tag(4, new, flags = 0x80), audio))

            // Assert
            assertThat(types).containsExactly(ContentType.MUSIC, ContentType.MUSIC)
        }

        @Test
        fun `only takes the values of Sonus when the file says anything`() {
            // Arrange (QA-10)
            val values = listOf("music", "PODCAST", "Music", "audiobook", "")

            // Act
            val types = values.map { typeOf(tag(3, frame(3, "TXXX", text("SONUS_TYPE", it))), audio) }

            // Assert
            assertThat(types)
                .containsExactly(
                    ContentType.MUSIC,
                    ContentType.PODCAST,
                    ContentType.MUSIC,
                    ContentType.UNKNOWN,
                    ContentType.UNKNOWN,
                ).inOrder()
        }

        @Test
        fun `infers nothing when the genre or the mark of other applications says podcast`() {
            // Arrange (QA-11)
            val genre = frame(3, "TCON", join(byteArrayOf(0), ascii("Podcast")))
            val mark = frame(3, "PCST", int(1))

            // Act
            val type = typeOf(tag(3, genre, mark), audio)

            // Assert
            assertThat(type).isEqualTo(ContentType.UNKNOWN)
        }
    }

    @Nested
    inner class M4a {
        private val start = box("ftyp", ascii("M4A "), int(0))

        private fun box(
            name: String,
            vararg content: ByteArray,
        ): ByteArray = join(*content).let { join(int(it.size + 8), ascii(name), it) }

        private fun tags(vararg items: ByteArray) =
            box("moov", box("mvhd", ByteArray(100)), box("udta", box("meta", int(0), box("ilst", *items))))

        private fun ownTag(
            name: String,
            value: String,
        ) = box(
            "----",
            box("mean", int(0), ascii("com.apple.iTunes")),
            box("name", int(0), ascii(name)),
            box("data", int(1), int(0), ascii(value)),
        )

        @Test
        fun `reads the type when the tags are after the audio`() {
            // Arrange
            val audio = box("mdat", ByteArray(200_000))
            val largeAudio = join(int(1), ascii("mdat"), int(0), int(100_016), ByteArray(100_000))
            val tags = tags(box("covr", ByteArray(50_000)), ownTag("OTHER", "music"), ownTag("SONUS_TYPE", "podcast"))

            // Act
            val types = listOf(typeOf(start, audio, tags), typeOf(start, largeAudio, tags))

            // Assert
            assertThat(types).containsExactly(ContentType.PODCAST, ContentType.PODCAST)
        }

        @Test
        fun `infers nothing when other applications say the kind of media`() {
            // Arrange (QA-11)
            val kinds = listOf(1, 21).map { box("stik", box("data", int(21), int(0), byteArrayOf(it.toByte()))) }

            // Act
            val types = kinds.map { typeOf(start, tags(it)) }

            // Assert
            assertThat(types).containsExactly(ContentType.UNKNOWN, ContentType.UNKNOWN)
        }
    }

    @Nested
    inner class Vorbis {
        private val identification = join(byteArrayOf(1), ascii("vorbis"), ByteArray(23))

        private fun comment(vararg entries: String): ByteArray {
            val texts = entries.map { join(littleInt(it.length), ascii(it)) }
            return join(littleInt(6), ascii("vendor"), littleInt(entries.size), *texts.toTypedArray())
        }

        /** The packet in pages of [partsPerPage] parts of up to 255 bytes. */
        private fun pages(
            packet: ByteArray,
            partsPerPage: Int = 255,
        ): ByteArray {
            val parts = List(packet.size / 255) { 255 } + packet.size % 255
            var offset = 0
            val pages =
                parts.chunked(partsPerPage).map { sizes ->
                    val content = packet.copyOfRange(offset, offset + sizes.sum())
                    offset += content.size
                    val table = sizes.map { it.toByte() }.toByteArray()
                    join(ascii("OggS"), ByteArray(22), byteArrayOf(sizes.size.toByte()), table, content)
                }
            return join(*pages.toTypedArray())
        }

        @Test
        fun `reads the type of a FLAC when it is after its other blocks`() {
            // Arrange
            val block = { kind: Int, content: ByteArray ->
                join(byteArrayOf(kind.toByte()), int(content.size).copyOfRange(1, 4), content)
            }
            val tags = block(0x84, comment("TITLE=Charla", "sonus_type=music"))

            // Act
            val type = typeOf(ascii("fLaC"), block(0, ByteArray(34)), block(6, ByteArray(90_000)), tags)

            // Assert
            assertThat(type).isEqualTo(ContentType.MUSIC)
        }

        @Test
        fun `reads the type of an OGG when an image takes several pages before it`() {
            // Arrange
            val image = "METADATA_BLOCK_PICTURE=" + "A".repeat(100_000)
            val packet = join(byteArrayOf(3), ascii("vorbis"), comment(image, "SONUS_TYPE=podcast"))

            // Act
            val type = typeOf(pages(identification), pages(packet, partsPerPage = 7))

            // Assert
            assertThat(type).isEqualTo(ContentType.PODCAST)
        }

        @Test
        fun `does not take the type of an OGG when its audio is Opus`() {
            // Arrange (Scenario 9)
            val packet = join(ascii("OpusTags"), comment("SONUS_TYPE=podcast"))

            // Act
            val type = typeOf(pages(join(ascii("OpusHead"), ByteArray(11))), pages(packet))

            // Assert
            assertThat(type).isEqualTo(ContentType.UNKNOWN)
        }

        @Test
        fun `is undefined when the file ends in any place before the type`() {
            // Arrange
            val packet = join(byteArrayOf(3), ascii("vorbis"), comment("TITLE=Duna", "SONUS_TYPE=podcast"))
            val file = join(pages(identification), pages(packet))

            // Act
            val types = (0 until file.size).map { typeOf(file.copyOf(it)) }

            // Assert
            assertThat(types.toSet()).containsExactly(ContentType.UNKNOWN)
        }
    }

    @Test
    fun `is undefined when the file is not audio`() {
        // Arrange
        val files = listOf(ByteArray(0), ascii("ID3"), ascii("any other thing that is long enough"))

        // Act
        val types = files.map { typeOf(it) }

        // Assert
        assertThat(types.toSet()).containsExactly(ContentType.UNKNOWN)
    }
}
