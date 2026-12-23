package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand

/** Test Data Builder for [PlayerCommand.RemoveFromQueue]. */
class RemoveFromQueueBuilder {
    private var queueItemId: Long = 100

    fun withQueueItemId(queueItemId: Long) = apply { this.queueItemId = queueItemId }

    fun build(): PlayerCommand.RemoveFromQueue = PlayerCommand.RemoveFromQueue(queueItemId)
}
