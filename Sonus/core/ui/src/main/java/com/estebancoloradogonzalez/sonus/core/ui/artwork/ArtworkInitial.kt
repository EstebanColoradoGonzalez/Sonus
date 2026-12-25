package com.estebancoloradogonzalez.sonus.core.ui.artwork

/** What stands for the artwork of something with this name, or "♪" when it has none. */
internal fun String?.toArtworkInitial(): String {
    val name = this?.trim().orEmpty()
    // A character may take two places, as an emoji does.
    return if (name.isEmpty()) "♪" else name.substring(0, name.offsetByCodePoints(0, 1)).uppercase()
}
