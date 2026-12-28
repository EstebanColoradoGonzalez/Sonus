package com.estebancoloradogonzalez.sonus.core.domain.usecase

import javax.inject.Inject

/** Tells that the app is shown or hidden: the library is updated each time it is shown (US-044 Scenario 2). */
class UpdateLibraryWhileVisibleUseCase
    @Inject
    constructor(
        private val libraryUpdates: LibraryUpdateCoordinator,
    ) {
        operator fun invoke(isVisible: Boolean) = libraryUpdates.onVisibilityChanged(isVisible)
    }
