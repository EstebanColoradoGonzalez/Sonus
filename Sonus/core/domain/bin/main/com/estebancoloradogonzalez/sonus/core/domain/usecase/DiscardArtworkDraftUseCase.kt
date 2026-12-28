package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkDraftRepository
import javax.inject.Inject

/** Leaves no copy of the image chosen in the form of a track, once it is of no use (US-043 RN-14). */
class DiscardArtworkDraftUseCase
    @Inject
    constructor(
        private val artworkDraftRepository: ArtworkDraftRepository,
    ) {
        suspend operator fun invoke() = artworkDraftRepository.clear()
    }
