package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.PlaybackException
import java.io.EOFException

/**
 * Whether [errorCode] proves that the file was read but cannot be decoded (US-029 RN-03). A decoder that does not start
 * proves nothing: the device may have been out of resources. A file that ends too soon, found in [cause], does.
 */
internal fun isDamagedFile(
    errorCode: Int,
    cause: Throwable?,
): Boolean =
    when (errorCode) {
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        -> true
        else -> generateSequence(cause) { it.cause }.any { it is EOFException }
    }
