package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveLibraryUpdateUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RescanLibraryUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.UpdateLibraryWithFolderUseCase
import javax.inject.Inject

/** The ways to bring the content of the source folders into the library, by itself or asking for it. */
class LibraryUpdateUseCases
    @Inject
    constructor(
        val observe: ObserveLibraryUpdateUseCase,
        val withFolder: UpdateLibraryWithFolderUseCase,
        val rescan: RescanLibraryUseCase,
    )
