package com.estebancoloradogonzalez.sonus.feature.player.presentation

/** A row of the list as it is laid out, in pixels from the top of the viewport. */
internal data class RowBounds(
    val index: Int,
    val top: Float,
    val size: Float,
) {
    val bottom: Float
        get() = top + size

    val center: Float
        get() = top + size / 2
}
