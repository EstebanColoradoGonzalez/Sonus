package com.estebancoloradogonzalez.sonus.core.ui.artwork

/** Identifies an image: the audio file that carries it, and which [version] of that file (US-040 Scenario 9). */
data class ArtworkKey(
    val uri: String,
    val version: Long,
)
