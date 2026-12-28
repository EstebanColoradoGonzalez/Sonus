package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.usecase.DiscardArtworkDraftUseCase
import io.mockk.coEvery
import io.mockk.mockk

/** For the forms where the artwork is not touched: only leaves no copy of it when it is closed. */
internal fun noArtworkUseCases(): EditTrackArtworkUseCases {
    val discardDraft = mockk<DiscardArtworkDraftUseCase>()
    coEvery { discardDraft() } returns Unit
    return EditTrackArtworkUseCases(mockk(), mockk(), mockk(), discardDraft)
}
