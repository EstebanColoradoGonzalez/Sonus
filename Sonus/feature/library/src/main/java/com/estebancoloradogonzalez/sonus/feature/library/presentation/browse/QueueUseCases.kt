package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.usecase.EnqueueUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.PlayContextUseCase
import javax.inject.Inject

/** The orders over the Playback Queue that [LibraryViewModel] relays: replacing it and adding to it. */
data class QueueUseCases
    @Inject
    constructor(
        val playContext: PlayContextUseCase,
        val enqueue: EnqueueUseCase,
    )
