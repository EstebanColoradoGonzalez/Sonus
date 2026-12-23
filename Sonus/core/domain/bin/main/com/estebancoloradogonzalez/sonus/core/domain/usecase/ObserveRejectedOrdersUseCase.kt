package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Observes the orders to play that the system rejected because another app has the audio (US-027 RN-07). */
class ObserveRejectedOrdersUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        operator fun invoke(): Flow<Unit> = playbackController.observeRejectedOrders()
    }
