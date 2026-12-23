package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.usecase.CycleRepeatModeUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SkipToNextUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SkipToPreviousUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.StopPlaybackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.TogglePlayPauseUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ToggleShuffleUseCase
import javax.inject.Inject

/** The parameterless transport orders [PlayerViewModel] relays, one per button of the full player. */
data class TransportUseCases
    @Inject
    constructor(
        val togglePlayPause: TogglePlayPauseUseCase,
        val skipToNext: SkipToNextUseCase,
        val skipToPrevious: SkipToPreviousUseCase,
        val stopPlayback: StopPlaybackUseCase,
        val cycleRepeatMode: CycleRepeatModeUseCase,
        val toggleShuffle: ToggleShuffleUseCase,
    )
