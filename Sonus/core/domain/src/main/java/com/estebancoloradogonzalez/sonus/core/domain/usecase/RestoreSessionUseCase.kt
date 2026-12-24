package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Takes up the saved session again, without playing it, when none is loaded (`TRG-ENV-05`, US-030). Pure delegation to
 * the [PlaybackController] port, where the live queue lives. Succeeds when there is a session, restored or not.
 */
class RestoreSessionUseCase
    @Inject
    constructor(
        private val playbackController: PlaybackController,
    ) {
        suspend operator fun invoke(): OperationResult<Unit> = playbackController.restoreSession()
    }
