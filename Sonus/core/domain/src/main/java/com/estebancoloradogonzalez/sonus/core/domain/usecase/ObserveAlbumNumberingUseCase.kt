package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumNumbering
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.CatalogBrowseRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Observes the numbers that an album already uses, leaving out the track that is being edited (US-042). */
class ObserveAlbumNumberingUseCase
    @Inject
    constructor(
        private val catalogBrowseRepository: CatalogBrowseRepository,
    ) {
        operator fun invoke(
            editedTrackId: TrackId,
            album: AlbumKey,
        ): Flow<OperationResult<AlbumNumbering>> =
            catalogBrowseRepository.albumNumbers(album).map { result ->
                when (result) {
                    is OperationResult.Success -> {
                        val otherTracks = result.data.filter { it.trackId != editedTrackId }
                        OperationResult.Success(AlbumNumbering(album, otherTracks))
                    }
                    is OperationResult.Failure -> result
                }
            }
    }
