package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Observes the notices about the tracks that were passed over because they cannot be played (US-029 RN-06). */
class ObserveSkipNoticesUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        operator fun invoke(): Flow<SkipNotice> = playbackController.observeSkipNotices()
    }
