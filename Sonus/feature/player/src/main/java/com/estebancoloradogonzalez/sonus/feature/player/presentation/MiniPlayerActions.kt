package com.estebancoloradogonzalez.sonus.feature.player.presentation

/** What the Listener can do from the mini-player (US-023). */
data class MiniPlayerActions(
    val onOpenPlayer: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onSkipToNext: () -> Unit,
)
