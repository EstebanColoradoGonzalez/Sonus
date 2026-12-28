package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkDraftRepository
import javax.inject.Inject

/** Recovers the image that was chosen when the system closed the app, or `null` when there is none (US-043 RN-14). */
class RestoreArtworkDraftUseCase
    @Inject
    constructor(
        private val artworkDraftRepository: ArtworkDraftRepository,
    ) {
        suspend operator fun invoke(): PreparedArtwork? = artworkDraftRepository.load()
    }
