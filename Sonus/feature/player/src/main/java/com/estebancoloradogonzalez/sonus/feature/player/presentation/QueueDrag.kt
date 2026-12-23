package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView

/**
 * A track being taken to another place of the queue (US-022): [queueItemId] would be left at [place] of the list, which
 * was [initialIds] when it was picked up. [isDropped] tells that it was already left there and is being saved.
 */
data class QueueDrag(
    val queueItemId: Long,
    val initialIds: List<Long>,
    val place: Int,
    val isDropped: Boolean = false,
) {
    /** The whole list with the track in its new place. */
    val orderedIds: List<Long>
        get() = (initialIds - queueItemId).toMutableList().apply { add(place, queueItemId) }

    /** Whether [tracks] are still the ones, in the same order, that the track was picked up from. */
    fun startsFrom(tracks: List<QueueTrackView>): Boolean = tracks.map { it.queueItemId } == initialIds

    /** [tracks] as they would be left. */
    fun arrange(tracks: List<QueueTrackView>): List<QueueTrackView> {
        val tracksById = tracks.associateBy { it.queueItemId }
        return orderedIds.mapNotNull(tracksById::get)
    }
}
