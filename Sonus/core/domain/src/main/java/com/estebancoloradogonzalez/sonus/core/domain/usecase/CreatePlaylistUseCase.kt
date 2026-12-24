package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.normalizePlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Creates an empty playlist (`TRG-PLST-01`, US-032). It is not retried: the Listener decides (Scenario 8). */
class CreatePlaylistUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
        private val timeProvider: TimeProvider,
    ) {
        suspend operator fun invoke(command: PlaylistCommand.Create): OperationResult<PlaylistId> {
            val name = normalizePlaylistName(command.name)
            return if (name.isEmpty()) {
                OperationResult.Failure(DomainError.ValidationBlankName)
            } else {
                playlistRepository.create(name, timeProvider.nowMs())
            }
        }
    }
