package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Skips to the next track of the queue (`TRG-PLAY-03`, §2.3). 1:1 with the trigger (blueprint §3): pure
 * delegation to the [PlaybackController] port, where the live queue state and the session persistence live.
 */
class SkipToNextUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke() = playbackController.skipToNext()
    }
