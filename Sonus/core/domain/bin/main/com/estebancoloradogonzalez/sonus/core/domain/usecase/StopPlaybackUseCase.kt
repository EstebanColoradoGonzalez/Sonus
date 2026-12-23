package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Stops playback and closes the session, keeping it resumable (`TRG-PLAY-06`, §2.3). 1:1 with the trigger
 * (blueprint §3): pure delegation to the [PlaybackController] port, where the live state and the session
 * persistence live.
 */
class StopPlaybackUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke() = playbackController.stop()
    }
