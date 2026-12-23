package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Whether a `PODCAST` can start at [positionMs], its listening point, once its file is prepared. It cannot when the
 * file, which may have changed, is now shorter (US-024 RN-09) or does not allow moving within it (US-024 RN-13).
 * [durationMs] is `0` when unknown.
 */
fun isUsableStart(
    positionMs: Long,
    durationMs: Long,
    isSeekable: Boolean,
): Boolean = positionMs == 0L || isSeekable && !isTrackEnd(positionMs, durationMs)
