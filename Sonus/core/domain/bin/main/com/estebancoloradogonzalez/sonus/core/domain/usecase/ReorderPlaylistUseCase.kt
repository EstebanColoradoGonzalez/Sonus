package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Moves a track within a playlist (`TRG-PLST-05`, US-036). The queue does not change, even if it came from that
 * playlist (RN-01). It is not retried: the Listener decides (Scenario 7).
 */
class ReorderPlaylistUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
        private val timeProvider: TimeProvider,
    ) {
        suspend operator fun invoke(command: PlaylistCommand.Reorder): OperationResult<Unit> =
            playlistRepository.reorder(
                command.playlistId,
                command.orderedTrackIds,
                command.movedTrackId,
                timeProvider.nowMs(),
            )
    }
