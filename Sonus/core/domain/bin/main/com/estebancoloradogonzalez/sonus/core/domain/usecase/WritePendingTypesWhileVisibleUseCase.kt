package com.estebancoloradogonzalez.sonus.core.domain.usecase

import javax.inject.Inject

/** Tells that the app is shown or hidden: the pending types are written each time it is shown (US-046 RN-05). */
class WritePendingTypesWhileVisibleUseCase
    @Inject
    constructor(
        private val typeWrites: TypeWriteCoordinator,
    ) {
        operator fun invoke(isVisible: Boolean) = typeWrites.onVisibilityChanged(isVisible)
    }
