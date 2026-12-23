package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Removes a place from the active queue (`TRG-QUEUE-02`, §2.3). 1:1 with the trigger (blueprint §3): pure delegation to
 * the [PlaybackController] port, where the live queue and its persistence live.
 */
class RemoveFromQueueUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke(command: PlayerCommand.RemoveFromQueue): OperationResult<Unit> =
            playbackController.removeFromQueue(command.queueItemId)
    }
