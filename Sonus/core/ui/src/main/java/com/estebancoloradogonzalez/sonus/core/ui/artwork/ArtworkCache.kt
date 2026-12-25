package com.estebancoloradogonzalez.sonus.core.ui.artwork

import androidx.compose.ui.graphics.ImageBitmap

private const val BYTES_PER_PIXEL = 4L

/** The last images seen, up to [maxBytes], only in memory (US-040 RN-05). It may be used from any thread. */
internal class ArtworkCache(
    private val maxBytes: Long,
) {
    /** The one seen longest ago goes first. */
    private val images = LinkedHashMap<ArtworkRequest, ImageBitmap>(INITIAL_CAPACITY, LOAD_FACTOR, true)
    private var bytes = 0L
    private val ImageBitmap.bytes: Long
        get() = BYTES_PER_PIXEL * width * height

    @Synchronized
    fun get(request: ArtworkRequest): ImageBitmap? = images[request]

    @Synchronized
    fun put(
        request: ArtworkRequest,
        image: ImageBitmap,
    ) {
        images.put(request, image)?.let { bytes -= it.bytes }
        bytes += image.bytes
        val oldest = images.values.iterator()
        while (bytes > maxBytes && oldest.hasNext()) {
            bytes -= oldest.next().bytes
            oldest.remove()
        }
    }

    private companion object {
        const val INITIAL_CAPACITY = 16
        const val LOAD_FACTOR = 0.75f
    }
}
