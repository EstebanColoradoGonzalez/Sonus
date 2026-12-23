package com.estebancoloradogonzalez.sonus.core.domain.model

import kotlin.random.Random

/**
 * Order in which the queue plays ([F-3]). A track is always identified by its position in the original order, so
 * changing the order never changes which track a position refers to. [positions] lists all of them as they play.
 */
data class QueueOrder(
    val positions: List<Int>,
) {
    /** What plays after [index], in order. */
    fun after(index: Int): List<Int> = positions.drop(positions.indexOf(index) + 1)

    /** What plays before [index], the closest first. */
    fun before(index: Int): List<Int> = positions.take(positions.indexOf(index)).reversed()

    companion object {
        /** The original order of a queue of [size] tracks. */
        fun sequential(size: Int): QueueOrder = QueueOrder(List(size) { it })

        /** A random order that starts at [first] and visits every other track once (US-019 RN-03/RN-04). */
        fun shuffled(
            size: Int,
            first: Int,
            random: Random,
        ): QueueOrder = QueueOrder(listOf(first) + (0 until size).filter { it != first }.shuffled(random))
    }
}
