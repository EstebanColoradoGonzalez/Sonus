package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Adds tracks to a playlist and tells how many it did not have yet (`TRG-PLST-03`, US-034). It is not retried: the
 * Listener decides (Scenario 6).
 */
class AddTracksToPlaylistUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
        private val timeProvider: TimeProvider,
    ) {
        suspend operator fun invoke(command: PlaylistCommand.AddTracks): OperationResult<Int> =
            playlistRepository.addTracks(command.playlistId, command.trackIds, timeProvider.nowMs())
    }
