package com.estebancoloradogonzalez.sonus.core.data.id3

private const val HEADER_BYTES = 4
private const val BYTE_MASK = 0xFF
private const val SYNC_MASK = 0xE0
private const val VERSION_SHIFT = 3
private const val VERSION_1 = 3
private const val VERSION_2 = 2
private const val RESERVED_VERSION = 1
private const val LAYER_3 = 1
private const val BITRATE_SHIFT = 4
private const val RATE_SHIFT = 2
private const val PADDING_SHIFT = 1
private const val TWO_BITS = 3
private const val RESERVED_RATE = 3
private const val DIVISOR_2_5 = 4
private const val KILO = 1000
private const val BYTES_FACTOR_1 = 144
private const val BYTES_FACTOR_2 = 72

/** In kbps by the index of the header; the first one is free and the last one is not valid. */
private val BITRATES_1 = listOf(0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320)
private val BITRATES_2 = listOf(0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160)
private val SAMPLE_RATES_1 = listOf(44_100, 48_000, 32_000)

/** How long the MPEG Layer III frame at [offset] is, or `null` when there is none. */
@Suppress("ReturnCount") // Each part of the header that is not valid ends the search.
internal fun ByteArray.mp3FrameBytesAt(offset: Int): Int? {
    if (offset + HEADER_BYTES > size || byteAt(offset) != BYTE_MASK) {
        return null
    }
    val kind = byteAt(offset + 1)
    val version = kind shr VERSION_SHIFT and TWO_BITS
    val isLayer3 = kind and SYNC_MASK == SYNC_MASK && kind shr 1 and TWO_BITS == LAYER_3
    val coding = byteAt(offset + 2)
    val rateIndex = coding shr RATE_SHIFT and TWO_BITS
    if (!isLayer3 || version == RESERVED_VERSION || rateIndex == RESERVED_RATE) {
        return null
    }
    val bitrates = if (version == VERSION_1) BITRATES_1 else BITRATES_2
    val bitrate = bitrates.getOrNull(coding shr BITRATE_SHIFT)?.takeIf { it > 0 } ?: return null
    val sampleRate = SAMPLE_RATES_1[rateIndex] / sampleRateDivisor(version)
    val factor = if (version == VERSION_1) BYTES_FACTOR_1 else BYTES_FACTOR_2
    return factor * bitrate * KILO / sampleRate + (coding shr PADDING_SHIFT and 1)
}

private fun sampleRateDivisor(version: Int): Int =
    when (version) {
        VERSION_1 -> 1
        VERSION_2 -> 2
        else -> DIVISOR_2_5
    }

private fun ByteArray.byteAt(index: Int): Int = this[index].toInt() and BYTE_MASK
