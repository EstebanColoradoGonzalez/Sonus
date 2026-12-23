package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Adds a track to the active queue (`TRG-QUEUE-01`, §2.3). 1:1 with the trigger (blueprint §3): pure delegation to the
 * [PlaybackController] port, where the live queue and its persistence live.
 */
class EnqueueUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke(command: PlayerCommand.Enqueue): OperationResult<Unit> =
            playbackController.enqueue(command.trackId, command.mode)
    }
