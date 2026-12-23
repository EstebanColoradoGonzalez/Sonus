package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import kotlin.random.Random

/** Repeatable randomness that can be told which order comes out of the next shuffle. */
class FakeRandom : Random() {
    private var source = Random(seed = 0)

    fun yieldNext(order: QueueOrder) {
        val seed =
            generateSequence(0) { it + 1 }.first { seed ->
                QueueOrder.shuffled(order.positions.size, order.positions.first(), Random(seed)) == order
            }
        source = Random(seed)
    }

    override fun nextBits(bitCount: Int): Int = source.nextBits(bitCount)
}
