package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackTypeRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Observes whether the file of a track already keeps its type (US-046 Scenario 7). */
class ObserveTypeFileStateUseCase
    @Inject
    constructor(
        private val trackTypes: TrackTypeRepository,
    ) {
        operator fun invoke(trackId: TrackId): Flow<TypeFileState> = trackTypes.observeFileState(trackId)
    }
