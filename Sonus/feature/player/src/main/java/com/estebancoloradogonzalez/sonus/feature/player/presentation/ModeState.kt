package com.estebancoloradogonzalez.sonus.feature.player.presentation

/** How a playback mode is now: [name] is what screen readers announce. */
internal data class ModeState(
    val name: String,
    val isActive: Boolean,
)
