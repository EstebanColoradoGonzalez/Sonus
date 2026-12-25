package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkRepository
import javax.inject.Inject

/** Reads the artwork in the audio file at the given `uri`, or `null` when there is none to show (US-040 RN-01). */
class LoadArtworkUseCase
    @Inject
    constructor(
        private val artworkRepository: ArtworkRepository,
    ) {
        suspend operator fun invoke(uri: String): ByteArray? = artworkRepository.read(uri)
    }
