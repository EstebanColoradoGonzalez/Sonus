package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One track moved within the queue (US-022 RN-02): it goes from the position [from] of the original order to [to], and
 * [order] is how the queue plays from now on. Both positions are the same when only the order it plays in changes. The
 * tracks between them move one position to fill the gap (see [relocate]).
 */
data class QueueMove(
    val from: Int,
    val to: Int,
    val order: QueueOrder,
) {
    /** Where the track that was at [position] is now. */
    fun relocate(position: Int): Int =
        when (position) {
            from -> to
            in from + 1..to -> position - 1
            in to until from -> position + 1
            else -> position
        }
}
