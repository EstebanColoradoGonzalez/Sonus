package com.estebancoloradogonzalez.sonus.core.ui.artwork

import androidx.compose.runtime.staticCompositionLocalOf

/** Loader of the whole app. Without one, every [ArtworkImage] shows its initial. */
val LocalArtworkLoader = staticCompositionLocalOf<ArtworkLoader?> { null }
