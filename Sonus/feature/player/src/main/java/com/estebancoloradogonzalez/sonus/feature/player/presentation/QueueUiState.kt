package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView

/**
 * What the queue screen shows (US-021). [tracks] is `null` until they are read, so the queue never looks empty
 * meanwhile. [currentQueueItemId] is `null` when the current track is not in the list.
 */
data class QueueUiState(
    val tracks: List<QueueTrackView>? = null,
    val currentQueueItemId: Long? = null,
) {
    /** Place of the current track in [tracks], or the first one. */
    val currentIndex: Int
        get() = tracks.orEmpty().indexOfFirst { it.queueItemId == currentQueueItemId }.coerceAtLeast(0)
}
