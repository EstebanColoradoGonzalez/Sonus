package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Advances the repeat mode of the session (`TRG-PLAY-07`, §2.3). 1:1 with the trigger
 * (blueprint §3): pure delegation to the [PlaybackController] port, where the live mode and its
 * persistence live.
 */
class CycleRepeatModeUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke() = playbackController.cycleRepeatMode()
    }
