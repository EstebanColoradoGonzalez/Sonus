package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import javax.inject.Inject

/**
 * Toggles playback between `PLAYING` and `PAUSED` (`TRG-PLAY-02`, §5.1). 1:1 with the trigger
 * (blueprint §3): pure delegation to the [PlaybackController] port, where the live-state branch, the
 * safe no-op (Escenario 4) and the pause-time persistence live. Kept as a use case so presentation
 * never touches a port directly and the surfaces (C1/C3) share one intention.
 */
class TogglePlayPauseUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke() = playbackController.togglePlayPause()
    }
