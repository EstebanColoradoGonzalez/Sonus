package com.estebancoloradogonzalez.sonus.core.domain.usecase

import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Observes whether the type of any track is being written in its file (US-046). */
class ObserveTypeWritingUseCase
    @Inject
    constructor(
        private val typeWrites: TypeWriteCoordinator,
    ) {
        operator fun invoke(): StateFlow<Boolean> = typeWrites.isWriting
    }
