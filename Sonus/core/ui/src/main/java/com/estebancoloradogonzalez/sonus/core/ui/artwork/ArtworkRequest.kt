package com.estebancoloradogonzalez.sonus.core.ui.artwork

/** An image ready to fill [targetPx]: by its longest side when [isWhole], or else by the shortest one, to crop it. */
data class ArtworkRequest(
    val key: ArtworkKey,
    val targetPx: Int,
    val isWhole: Boolean,
)
