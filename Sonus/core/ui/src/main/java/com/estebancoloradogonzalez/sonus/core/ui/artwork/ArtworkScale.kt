package com.estebancoloradogonzalez.sonus.core.ui.artwork

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** How many times longer than the target a side may be, however narrow the image is. */
private const val MAX_STRETCH = 4f

/**
 * How to reduce an image while it is decoded, so it is never whole in memory (US-040 RN-08): only one of every
 * [sampleSize] pixels is read, and what is left goes from [sampledSide] to [targetSide], its longest side.
 */
internal data class ArtworkScale(
    val sampleSize: Int,
    val sampledSide: Int,
    val targetSide: Int,
)

/** Scale for an image of [width] x [height] to serve [request]. It is never enlarged. */
internal fun ArtworkRequest.scaleFor(
    width: Int,
    height: Int,
): ArtworkScale {
    val longest = max(width, height)
    val fitted = if (isWhole) longest else min(width, height)
    val ratio = minOf(1f, targetPx.toFloat() / fitted, MAX_STRETCH * targetPx / longest)
    // The decoder only takes powers of two.
    val sampleSize = (1 / ratio).toInt().takeHighestOneBit()
    return ArtworkScale(
        sampleSize = sampleSize,
        sampledSide = max(1, longest / sampleSize),
        targetSide = max(1, (longest * ratio).roundToInt()),
    )
}
