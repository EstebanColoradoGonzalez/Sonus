package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Seeks within the current track (`TRG-PLAY-05`, §2.3). 1:1 with the trigger (blueprint §3): pure
 * delegation to the [PlaybackController] port, where the live state and the session persistence live.
 */
class SeekToUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke(command: PlayerCommand.SeekTo) =
            playbackController.seekTo(command.positionMs, command.playthroughId)
    }
