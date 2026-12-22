package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Observes the real-time engine state for presentation (`TRG-OBS-01`, §2.5). */
class ObserveNowPlayingUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        operator fun invoke(): Flow<NowPlayingState> = playbackController.observeNowPlaying()
    }
