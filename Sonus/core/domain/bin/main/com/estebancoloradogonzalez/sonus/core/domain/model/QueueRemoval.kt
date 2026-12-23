package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One track removed from the queue (US-021 RN-03): [index] was its position in the original order and [order] is how
 * the reduced queue plays. The tracks after [index] move one position back (see [relocate]).
 */
data class QueueRemoval(
    val index: Int,
    val order: QueueOrder,
) {
    /** Where the track that was at [position] is now, or `null` when it is the one removed. */
    fun relocate(position: Int): Int? =
        when {
            position == index -> null
            position > index -> position - 1
            else -> position
        }
}
