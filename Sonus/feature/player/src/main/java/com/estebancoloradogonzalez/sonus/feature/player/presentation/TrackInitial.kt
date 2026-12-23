package com.estebancoloradogonzalez.sonus.feature.player.presentation

/** What stands for the artwork of a track with this title, which is `null` when unknown. */
internal fun String?.toTrackInitial(): String = (this?.take(1) ?: "♪").uppercase()
