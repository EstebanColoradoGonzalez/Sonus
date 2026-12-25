package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkKey

/** The image to show, told apart from the one its file had before (US-040 Scenario 9). */
internal fun ArtworkSource.toArtworkKey(): ArtworkKey = ArtworkKey(uri, fileLastModifiedMs)
