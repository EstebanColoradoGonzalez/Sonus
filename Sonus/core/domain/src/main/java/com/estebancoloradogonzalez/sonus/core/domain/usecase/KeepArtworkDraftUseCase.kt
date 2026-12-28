package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkDraftRepository
import javax.inject.Inject

/** Keeps the image chosen in the form of a track in case the system closes the app (US-043 RN-14). */
class KeepArtworkDraftUseCase
    @Inject
    constructor(
        private val artworkDraftRepository: ArtworkDraftRepository,
    ) {
        suspend operator fun invoke(image: PreparedArtwork) = artworkDraftRepository.save(image)
    }
