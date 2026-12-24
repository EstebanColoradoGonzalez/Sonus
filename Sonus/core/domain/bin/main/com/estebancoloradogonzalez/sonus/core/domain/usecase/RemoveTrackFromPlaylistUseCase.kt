package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Takes a track out of a playlist and tells whether it was there (`TRG-PLST-04`, US-035). It is not retried: the
 * Listener decides (Scenario 8).
 */
class RemoveTrackFromPlaylistUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
        private val timeProvider: TimeProvider,
    ) {
        suspend operator fun invoke(command: PlaylistCommand.RemoveTrack): OperationResult<Boolean> =
            playlistRepository.removeTrack(command.playlistId, command.trackId, timeProvider.nowMs())
    }
