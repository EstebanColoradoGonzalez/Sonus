package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.normalizePlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Renames a playlist (`TRG-PLST-02`, US-033). It is not retried: the Listener decides (Scenario 9). */
class RenamePlaylistUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
        private val timeProvider: TimeProvider,
    ) {
        suspend operator fun invoke(command: PlaylistCommand.Rename): OperationResult<Unit> {
            val name = normalizePlaylistName(command.newName)
            return if (name.isEmpty()) {
                OperationResult.Failure(DomainError.ValidationBlankName)
            } else {
                playlistRepository.rename(command.playlistId, name, timeProvider.nowMs())
            }
        }
    }
