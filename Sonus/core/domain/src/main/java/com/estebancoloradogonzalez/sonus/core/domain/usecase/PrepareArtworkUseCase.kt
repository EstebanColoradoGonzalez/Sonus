package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkPreparer
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Opens the image chosen by the Listener, as it would be saved (US-043 Scenarios 2 and 9). */
class PrepareArtworkUseCase
    @Inject
    constructor(
        private val artworkPreparer: ArtworkPreparer,
    ) {
        suspend operator fun invoke(uri: String): OperationResult<PreparedArtwork> = artworkPreparer.prepare(uri)
    }
