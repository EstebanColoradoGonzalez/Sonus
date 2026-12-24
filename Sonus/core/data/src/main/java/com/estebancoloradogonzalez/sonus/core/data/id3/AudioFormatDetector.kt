package com.estebancoloradogonzalez.sonus.core.data.id3

import java.io.BufferedInputStream
import java.io.InputStream

private const val WINDOW_BYTES = 64 * 1024
private const val ID3_HEADER_BYTES = 10
private const val ID3_SIZE_OFFSET = 6
private const val OGG_SEGMENTS_OFFSET = 26
private const val MP4_BRAND_OFFSET = 8
private const val MP4_BRAND_BYTES = 4
private const val BYTE_MASK = 0xFF
private const val VORBIS_IDENTIFICATION = "\u0001vorbis"

/** What a file of audio only in an MP4 container says it is; a video or a voice recording says something else. */
private val MP4_BRANDS = listOf("M4A", "M4B", "mp4", "iso")

/** The format of the file that starts with [input], or `null` when its tags cannot be written (US-031 RN-14). */
internal fun detectAudioFormat(input: InputStream): AudioFormat? {
    val buffered = BufferedInputStream(input, WINDOW_BYTES)
    val hasId3 = buffered.skipId3Tags()
    val start = buffered.readUpTo(WINDOW_BYTES)
    return when {
        start.hasTextAt(0, "fLaC") -> AudioFormat.FLAC
        start.isOggVorbis() -> AudioFormat.OGG
        start.isMp4Audio() -> AudioFormat.M4A
        // Without a tag, only a file that starts like an MP3 is searched: any other could have its pattern by chance.
        (hasId3 || start.firstOrNull() in MP3_STARTS) && start.hasMp3Frames() -> AudioFormat.MP3
        else -> null
    }
}

/** What an MP3 without a tag starts with: a frame, or silence left by whoever removed the tag. */
private val MP3_STARTS = listOf(BYTE_MASK.toByte(), 0.toByte())

private fun BufferedInputStream.skipId3Tags(): Boolean {
    var isFound = false
    while (true) {
        mark(ID3_HEADER_BYTES)
        val header = readUpTo(ID3_HEADER_BYTES)
        if (header.size < ID3_HEADER_BYTES || !header.hasTextAt(0, "ID3")) {
            reset()
            return isFound
        }
        isFound = true
        skipFully(header.synchsafeIntAt(ID3_SIZE_OFFSET).toLong())
    }
}

private fun ByteArray.isOggVorbis(): Boolean {
    val segmentCount = getOrNull(OGG_SEGMENTS_OFFSET)?.let { it.toInt() and BYTE_MASK } ?: return false
    return hasTextAt(0, "OggS") && hasTextAt(OGG_SEGMENTS_OFFSET + 1 + segmentCount, VORBIS_IDENTIFICATION)
}

private fun ByteArray.isMp4Audio(): Boolean {
    if (!hasTextAt(MP4_BRAND_BYTES, "ftyp") || size < MP4_BRAND_OFFSET + MP4_BRAND_BYTES) {
        return false
    }
    return MP4_BRANDS.any { hasTextAt(MP4_BRAND_OFFSET, it) }
}

/** Whether a frame is followed by another one, which hardly happens by chance. */
private fun ByteArray.hasMp3Frames(): Boolean =
    indices.any { index ->
        val next = mp3FrameBytesAt(index)?.let { index + it }
        next != null && (next == size || mp3FrameBytesAt(next) != null)
    }

internal fun ByteArray.hasTextAt(
    offset: Int,
    text: String,
): Boolean = text.indices.all { getOrNull(offset + it) == text[it].code.toByte() }
