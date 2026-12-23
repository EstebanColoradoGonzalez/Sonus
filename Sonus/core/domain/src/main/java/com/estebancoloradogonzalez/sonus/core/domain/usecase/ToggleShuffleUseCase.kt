package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Turns shuffle on or off (`TRG-PLAY-08`, §2.3). 1:1 with the trigger (blueprint §3): pure delegation to the
 * [PlaybackController] port, where the live mode, the order of the queue and their persistence live.
 */
class ToggleShuffleUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke() = playbackController.toggleShuffle()
    }
