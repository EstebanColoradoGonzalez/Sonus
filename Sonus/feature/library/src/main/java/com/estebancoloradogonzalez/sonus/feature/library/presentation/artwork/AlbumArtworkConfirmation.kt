package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange

/** What the Listener is asked to confirm: [change], in the tracks that [plan] says. */
data class AlbumArtworkConfirmation(
    val change: ArtworkChange,
    val plan: AlbumArtworkPlan,
)
