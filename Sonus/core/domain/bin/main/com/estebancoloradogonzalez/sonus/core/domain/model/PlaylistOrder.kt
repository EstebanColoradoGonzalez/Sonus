package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Every track of a playlist, in its order. The ones in [hiddenIds] are not seen in it, because Sonus did not find them
 * when playing them, but they keep their place (US-036 RN-07).
 */
data class PlaylistOrder(
    val trackIds: List<TrackId>,
    val hiddenIds: Set<TrackId> = emptySet(),
) {
    /**
     * The order after moving [movedTrackId] to its place in [orderedTrackIds], which lists the tracks that are seen. It
     * goes right before the one that follows it there, so after the hidden ones in that place. Returns `null` when that
     * list is not the one that is seen with that track moved, because the playlist changed.
     */
    fun moving(
        orderedTrackIds: List<TrackId>,
        movedTrackId: TrackId,
    ): List<TrackId>? {
        val seenIds = trackIds.filterNot(hiddenIds::contains)
        val isSameContent = movedTrackId in seenIds && orderedTrackIds.size == seenIds.size
        return when {
            !isSameContent || orderedTrackIds - movedTrackId != seenIds - movedTrackId -> null
            orderedTrackIds == seenIds -> trackIds
            else -> {
                val nextId = orderedTrackIds.getOrNull(orderedTrackIds.indexOf(movedTrackId) + 1)
                val others = trackIds - movedTrackId
                val place = nextId?.let(others::indexOf) ?: others.size
                others.take(place) + movedTrackId + others.drop(place)
            }
        }
    }
}
