package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.usecase.DiscardArtworkDraftUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.KeepArtworkDraftUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.PrepareArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RestoreArtworkDraftUseCase
import javax.inject.Inject

/** What the form of a track does with the image chosen before saving it (US-043). */
data class EditTrackArtworkUseCases
    @Inject
    constructor(
        val prepare: PrepareArtworkUseCase,
        val keepDraft: KeepArtworkDraftUseCase,
        val restoreDraft: RestoreArtworkDraftUseCase,
        val discardDraft: DiscardArtworkDraftUseCase,
    )
