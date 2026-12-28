package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Observes the progress and the end of changing the artwork of an album (US-043 Scenario 4). */
class ObserveAlbumArtworkStateUseCase
    @Inject
    constructor(
        private val albumArtworkCoordinator: AlbumArtworkCoordinator,
    ) {
        operator fun invoke(): Flow<AlbumArtworkState> = albumArtworkCoordinator.state
    }
