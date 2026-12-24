package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.annotation.StringRes

/** Something that can be done with a track from its menu. */
internal data class TrackOption(
    @StringRes val labelRes: Int,
    val onSelect: () -> Unit,
)
