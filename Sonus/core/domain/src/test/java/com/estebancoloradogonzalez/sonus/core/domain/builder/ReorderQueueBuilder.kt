package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand

/** Test Data Builder for [PlayerCommand.ReorderQueue]. */
class ReorderQueueBuilder {
    private var orderedQueueItemIds: List<Long> = listOf(101, 100)
    private var movedQueueItemId: Long = 101

    fun withOrder(vararg queueItemIds: Long) = apply { orderedQueueItemIds = queueItemIds.toList() }

    fun withMoved(queueItemId: Long) = apply { movedQueueItemId = queueItemId }

    fun build(): PlayerCommand.ReorderQueue = PlayerCommand.ReorderQueue(orderedQueueItemIds, movedQueueItemId)
}
