package com.estebancoloradogonzalez.sonus.core.data.artwork

/** Limits of US-043 RN-03. */
private const val MAX_SIDE_PX = 1_500
private const val MAX_BYTES = 1_000_000

/** The lowest one still looks right on the full screen. From there on, the image is made smaller. */
private val QUALITIES = listOf(90, 80, 70, 60)
private const val SIDE_STEP = 0.8

/**
 * Encodes an image whose longest side is [longestSide] so that it fits in the limits of the audio files: lowers its
 * quality first and its size later, and never enlarges it. [resize] gives the image with another longest side, and
 * [compress] encodes it.
 */
internal fun <T> encodeWithinLimits(
    longestSide: Int,
    resize: (Int) -> T,
    compress: (T, Int) -> ByteArray,
): Pair<T, ByteArray> =
    generateSequence(minOf(longestSide, MAX_SIDE_PX)) { (it * SIDE_STEP).toInt().coerceAtLeast(1) }
        .flatMap { side ->
            val image = resize(side)
            QUALITIES.asSequence().map { image to compress(image, it) }
        }
        .first { (_, bytes) -> bytes.size <= MAX_BYTES }

/** One of every how many pixels has to be read for the longest side to keep, at least, the largest size allowed. */
internal fun sampleSizeFor(longestSide: Int): Int = (longestSide / MAX_SIDE_PX).coerceAtLeast(1).takeHighestOneBit()
