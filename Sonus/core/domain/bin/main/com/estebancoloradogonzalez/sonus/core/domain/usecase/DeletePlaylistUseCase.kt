package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Deletes a playlist (`TRG-PLST-06`, US-037). It is not retried: the Listener decides (Scenario 8). */
class DeletePlaylistUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
    ) {
        suspend operator fun invoke(command: PlaylistCommand.Delete): OperationResult<Unit> =
            playlistRepository.delete(command.playlistId)
    }
