package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * One track added to the queue (US-020 RN-04): [index] is its position in the original order and [order] is how
 * the enlarged queue plays. The tracks from [index] on move one position forward (see [relocate]).
 */
data class QueueInsertion(
    val index: Int,
    val order: QueueOrder,
) {
    /** Where the track that was at [position] is now. */
    fun relocate(position: Int): Int = if (position >= index) position + 1 else position
}
