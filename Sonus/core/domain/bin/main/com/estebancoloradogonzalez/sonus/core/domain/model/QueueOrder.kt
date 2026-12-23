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

    /** The track next to [index] in this order: the one before it, or the one after it when it is the first. */
    fun closestTo(index: Int): Int = (before(index) + after(index)).first()

    /**
     * Adds a track after [current], or at the end, in both orders at once (US-020 RN-04). The others keep their
     * relative order, also the random one.
     */
    fun inserting(
        current: Int,
        mode: EnqueueMode,
    ): QueueInsertion {
        val (index, place) =
            when (mode) {
                EnqueueMode.PLAY_NEXT -> current + 1 to positions.indexOf(current) + 1
                EnqueueMode.APPEND -> positions.size to positions.size
            }
        val relocated = positions.map { if (it >= index) it + 1 else it }
        return QueueInsertion(index, QueueOrder(relocated.take(place) + index + relocated.drop(place)))
    }

    /** Takes the track at [index] out of both orders at once (US-021 RN-03). The others keep their relative order. */
    fun removing(index: Int): QueueRemoval {
        val remaining = positions.filter { it != index }
        return QueueRemoval(index, QueueOrder(remaining.map { if (it > index) it - 1 else it }))
    }

    /**
     * Moves the track at [index] right before the one at [successor], or to the end when it is `null` (US-022 RN-02).
     * The others keep their relative order. With [isShuffled] only the order it plays in changes; otherwise this is the
     * original order, which changes too.
     */
    fun moving(
        index: Int,
        successor: Int?,
        isShuffled: Boolean,
    ): QueueMove {
        val others = positions.filter { it != index }
        val place = successor?.let(others::indexOf) ?: others.size
        return if (isShuffled) {
            QueueMove(index, index, QueueOrder(others.take(place) + index + others.drop(place)))
        } else {
            QueueMove(index, place, this)
        }
    }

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
