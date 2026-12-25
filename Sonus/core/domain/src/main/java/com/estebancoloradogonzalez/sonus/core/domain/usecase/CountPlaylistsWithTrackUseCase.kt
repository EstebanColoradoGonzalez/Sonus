package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Tells how many playlists a track would leave if its file were deleted (US-038 RN-13). */
class CountPlaylistsWithTrackUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
    ) {
        suspend operator fun invoke(trackId: TrackId): OperationResult<Int> = playlistRepository.countWithTrack(trackId)
    }
