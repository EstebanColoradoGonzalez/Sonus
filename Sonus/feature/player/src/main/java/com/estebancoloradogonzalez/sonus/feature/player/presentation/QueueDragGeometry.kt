package com.estebancoloradogonzalez.sonus.feature.player.presentation

/**
 * Place of the list where the row [dragged], laid out at its current index, would be left: it takes the one of the
 * furthest of the visible [rows] whose center it has gone past.
 */
internal fun placeOf(
    dragged: RowBounds,
    rows: List<RowBounds>,
): Int {
    val below = rows.filter { it.index > dragged.index && it.center < dragged.bottom }
    val above = rows.filter { it.index < dragged.index && it.center > dragged.top }
    return below.maxOfOrNull { it.index } ?: above.minOfOrNull { it.index } ?: dragged.index
}

/**
 * How fast the list must scroll while the row [dragged] sticks out of a viewport of [viewportSize]: from `-1`, towards
 * the beginning, to `1`. It is at its fastest once half of the row is out.
 */
internal fun scrollSpeedOf(
    dragged: RowBounds,
    viewportSize: Float,
): Float {
    val overflow =
        when {
            dragged.top < 0 -> dragged.top
            dragged.bottom > viewportSize -> dragged.bottom - viewportSize
            else -> 0f
        }
    return (overflow / (dragged.size / 2)).coerceIn(-1f, 1f)
}
