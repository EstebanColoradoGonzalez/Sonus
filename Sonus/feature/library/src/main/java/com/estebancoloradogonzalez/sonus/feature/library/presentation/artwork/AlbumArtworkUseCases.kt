package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import com.estebancoloradogonzalez.sonus.core.domain.usecase.ChangeAlbumArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DismissAlbumArtworkResultUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumArtworkPlanUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumArtworkStateUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.PrepareArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.StopAlbumArtworkUseCase
import javax.inject.Inject

/** The steps of changing the artwork of an album (US-043). */
data class AlbumArtworkUseCases
    @Inject
    constructor(
        val prepare: PrepareArtworkUseCase,
        val observePlan: ObserveAlbumArtworkPlanUseCase,
        val change: ChangeAlbumArtworkUseCase,
        val observeState: ObserveAlbumArtworkStateUseCase,
        val stop: StopAlbumArtworkUseCase,
        val dismissResult: DismissAlbumArtworkResultUseCase,
    )
