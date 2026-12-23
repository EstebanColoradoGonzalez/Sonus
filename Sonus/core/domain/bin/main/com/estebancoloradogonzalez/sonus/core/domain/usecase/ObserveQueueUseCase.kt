package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Observes the saved queue in the order it plays (`TRG-OBS-02`, §2.5). */
class ObserveQueueUseCase
    @Inject
    constructor(
        private val sessionRepository: SessionRepository,
    ) {
        operator fun invoke(): Flow<List<QueueTrackView>> = sessionRepository.observeQueue()
    }
