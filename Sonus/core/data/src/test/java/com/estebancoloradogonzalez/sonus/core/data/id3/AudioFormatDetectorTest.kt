package com.estebancoloradogonzalez.sonus.core.data.id3

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AudioFormatDetectorTest {
    /** MPEG 1 Layer III at 128 kbps and 44.1 kHz: each frame is 417 bytes long. */
    private val mp3Frame = bytes(0xFF, 0xFB, 0x90, 0x00) + ByteArray(413)

    private fun bytes(vararg values: Int) = values.map { it.toByte() }.toByteArray()

    private fun id3Tag(size: Int) =
        "ID3".toByteArray() + bytes(4, 0, 0, 0, 0, size shr 7, size and 0x7F) + ByteArray(size)

    private fun oggWith(packet: String) =
        "OggS".toByteArray() + ByteArray(22) + bytes(1, packet.length) + packet.toByteArray()

    private fun mp4With(brand: String) = bytes(0, 0, 0, 24) + "ftyp$brand".toByteArray() + ByteArray(12)

    private fun detectAll(vararg files: ByteArray) = files.map { detectAudioFormat(it.inputStream()) }

    @Test
    fun `tells the format when its tags can be written`() {
        // Arrange
        val flac = "fLaC".toByteArray() + ByteArray(38)

        // Act
        val formats =
            detectAll(
                mp3Frame + mp3Frame,
                flac,
                oggWith("\u0001vorbis"),
                mp4With("M4A "),
                mp4With("mp42"),
                mp4With("isom"),
            )

        // Assert
        assertThat(formats)
            .containsExactly(
                AudioFormat.MP3,
                AudioFormat.FLAC,
                AudioFormat.OGG,
                AudioFormat.M4A,
                AudioFormat.M4A,
                AudioFormat.M4A,
            ).inOrder()
    }

    @Test
    fun `finds the audio when there are tags or silence before it`() {
        // Arrange
        val afterTwoTags = id3Tag(300) + id3Tag(20) + mp3Frame + mp3Frame
        val afterZeros = id3Tag(300) + ByteArray(2_000) + mp3Frame + mp3Frame
        val flacAfterTag = id3Tag(300) + "fLaC".toByteArray()

        // Act
        val formats = detectAll(afterTwoTags, afterZeros, flacAfterTag)

        // Assert
        assertThat(formats).containsExactly(AudioFormat.MP3, AudioFormat.MP3, AudioFormat.FLAC).inOrder()
    }

    @Test
    fun `finds no format when its tags cannot be written`() {
        // Arrange
        val opus = oggWith("OpusHead")
        val wav = "RIFF".toByteArray() + ByteArray(4) + "WAVEfmt ".toByteArray()
        val aac = bytes(0xFF, 0xF1, 0x50, 0x80) + ByteArray(600)
        val recording = mp4With("3gp4")

        // Act
        val formats = detectAll(opus, wav, aac, recording)

        // Assert
        assertThat(formats).containsExactly(null, null, null, null)
    }

    @Test
    fun `finds no format when the file is cut or is not audio`() {
        // Arrange
        val loneHeader = bytes(0xFF, 0xFB, 0x90, 0x00) + ByteArray(1_000)
        val cutTag = "ID3".toByteArray() + bytes(4, 0)

        // Act
        val formats = detectAll(ByteArray(0), ByteArray(3_000), loneHeader, cutTag, "OggS".toByteArray())

        // Assert
        assertThat(formats.toSet()).containsExactly(null)
    }
}
