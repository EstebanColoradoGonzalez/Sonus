package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.LibraryUpdateState
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Observes what the automatic update of the library is doing (US-044). */
class ObserveLibraryUpdateUseCase
    @Inject
    constructor(
        private val libraryUpdates: LibraryUpdateCoordinator,
    ) {
        operator fun invoke(): StateFlow<LibraryUpdateState> = libraryUpdates.state
    }
