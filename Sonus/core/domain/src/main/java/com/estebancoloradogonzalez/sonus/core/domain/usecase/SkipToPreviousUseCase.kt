package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Restarts the current track or skips to the previous one (`TRG-PLAY-04`, §2.3). 1:1 with the trigger
 * (blueprint §3): pure delegation to the [PlaybackController] port, where the restart threshold is
 * evaluated against the live position.
 */
class SkipToPreviousUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke() = playbackController.skipToPrevious()
    }
