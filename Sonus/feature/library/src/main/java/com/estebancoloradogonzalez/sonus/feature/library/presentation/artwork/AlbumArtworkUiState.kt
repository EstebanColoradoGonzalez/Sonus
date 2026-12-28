package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState

/**
 * State of the artwork of the album on screen (US-043). [hasArtwork] tells that a track of it carries any, whatever the
 * search shows. [confirmation] is what is being asked, or `null` when nothing is, and [progress] how the last change
 * goes, even if it is of another album.
 */
data class AlbumArtworkUiState(
    val hasArtwork: Boolean = false,
    val confirmation: AlbumArtworkConfirmation? = null,
    val progress: AlbumArtworkState = AlbumArtworkState.Idle,
)
