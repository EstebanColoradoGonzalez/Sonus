package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView

/**
 * What the queue screen shows (US-021). [tracks] is `null` until they are read, so the queue never looks empty
 * meanwhile. [currentQueueItemId] is `null` when the current track is not in the list. While a track is dragged
 * (US-022), [draggedQueueItemId] tells which one and [tracks] shows it where it would be left.
 */
data class QueueUiState(
    val tracks: List<QueueTrackView>? = null,
    val currentQueueItemId: Long? = null,
    val draggedQueueItemId: Long? = null,
) {
    /** Place of the current track in [tracks], or the first one. */
    val currentIndex: Int
        get() = tracks.orEmpty().indexOfFirst { it.queueItemId == currentQueueItemId }.coerceAtLeast(0)
}
