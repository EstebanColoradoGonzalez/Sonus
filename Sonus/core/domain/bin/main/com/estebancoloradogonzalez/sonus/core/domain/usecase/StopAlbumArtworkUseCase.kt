package com.estebancoloradogonzalez.sonus.core.domain.usecase

import javax.inject.Inject

/** Leaves the rest of the tracks of the album as they are (US-043 Scenario 7). */
class StopAlbumArtworkUseCase
    @Inject
    constructor(
        private val albumArtworkCoordinator: AlbumArtworkCoordinator,
    ) {
        operator fun invoke() = albumArtworkCoordinator.stop()
    }
