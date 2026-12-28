package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.port.AlbumArtworkKeeper
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Starts to change the artwork of the tracks of an album, as confirmed by the Listener (US-043 Scenarios 4 and 5).
 * Fails with `ScanInProgress` when the files are busy (RN-13).
 */
class ChangeAlbumArtworkUseCase
    @Inject
    constructor(
        private val albumArtworkCoordinator: AlbumArtworkCoordinator,
        private val albumArtworkKeeper: AlbumArtworkKeeper,
    ) {
        suspend operator fun invoke(
            plan: AlbumArtworkPlan,
            change: ArtworkChange,
        ): OperationResult<Unit> {
            val result = albumArtworkCoordinator.start(plan, change)
            when (result) {
                is OperationResult.Success -> albumArtworkKeeper.keepWorking()
                is OperationResult.Failure -> Unit
            }
            return result
        }
    }
