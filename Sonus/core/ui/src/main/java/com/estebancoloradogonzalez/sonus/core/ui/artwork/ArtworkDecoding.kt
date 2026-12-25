package com.estebancoloradogonzalez.sonus.core.ui.artwork

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** The image encoded in [bytes], reduced for [request], or `null` when it is damaged or does not fit in memory. */
@Suppress("SwallowedException") // There is nothing to show in either case (US-040 Scenario 7, RN-08).
internal fun decodeArtwork(
    bytes: ByteArray,
    request: ArtworkRequest,
): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }
    val scale = request.scaleFor(bounds.outWidth, bounds.outHeight)
    val options =
        BitmapFactory.Options().apply {
            inSampleSize = scale.sampleSize
            // The decoder scales from one density to the other.
            inDensity = scale.sampledSide
            inTargetDensity = scale.targetSide
        }
    return try {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()?.also { it.prepareToDraw() }
    } catch (error: OutOfMemoryError) {
        null
    }
}
