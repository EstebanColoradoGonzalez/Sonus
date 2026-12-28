package com.estebancoloradogonzalez.sonus.core.domain.usecase

import javax.inject.Inject

/** The Listener has seen how changing the artwork of an album ended (US-043 RN-16). */
class DismissAlbumArtworkResultUseCase
    @Inject
    constructor(
        private val albumArtworkCoordinator: AlbumArtworkCoordinator,
    ) {
        operator fun invoke() = albumArtworkCoordinator.dismiss()
    }
