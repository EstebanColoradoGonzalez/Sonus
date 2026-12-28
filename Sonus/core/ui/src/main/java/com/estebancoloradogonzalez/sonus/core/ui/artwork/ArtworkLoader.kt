package com.estebancoloradogonzalez.sonus.core.ui.artwork

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Loads the images away from the thread of the interface and keeps the last ones in memory, up to `maxBytes` (US-040
 * RN-05, RN-06). Only a few are read at a time: whoever stops waiting before its turn, because its row was scrolled
 * past, reads nothing. A failure is not remembered, so it is tried again the next time. [read] gives the encoded image
 * of the file at a `uri`, or `null` when there is none to show.
 */
class ArtworkLoader internal constructor(
    private val read: suspend (String) -> ByteArray?,
    private val decode: (ByteArray, ArtworkRequest) -> ImageBitmap?,
    private val dispatcher: CoroutineDispatcher,
    maxBytes: Long,
) {
    private val cache = ArtworkCache(maxBytes)
    private val turns = Semaphore(MAX_READS)

    constructor(
        read: suspend (String) -> ByteArray?,
        dispatcher: CoroutineDispatcher,
        maxBytes: Long,
    ) : this(read, ::decodeArtwork, dispatcher, maxBytes)

    /** The image for [request] if it is in memory. */
    fun cached(request: ArtworkRequest): ImageBitmap? = cache.get(request)

    /** The image for [request], or `null` when it cannot be shown. */
    suspend fun load(request: ArtworkRequest): ImageBitmap? =
        cached(request) ?: turns.withPermit {
            // Another row may have loaded it meanwhile.
            cached(request) ?: read(request.key.uri)?.let { bytes ->
                withContext(dispatcher) { decode(bytes, request)?.also { cache.put(request, it) } }
            }
        }

    /** The image in [encoded], or `null` when it cannot be shown. It is in no audio file yet, so it is not kept. */
    internal suspend fun open(
        encoded: ByteArray,
        targetPx: Int,
    ): ImageBitmap? = withContext(dispatcher) { decode(encoded, ArtworkRequest(UNSAVED, targetPx, isWhole = true)) }

    internal companion object {
        private val UNSAVED = ArtworkKey(uri = "", version = 0)

        const val MAX_READS = 3
    }
}
