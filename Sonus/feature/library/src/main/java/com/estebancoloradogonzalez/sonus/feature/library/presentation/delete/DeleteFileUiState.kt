package com.estebancoloradogonzalez.sonus.feature.library.presentation.delete

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/**
 * State of the dialog that confirms deleting the file of a track (US-038). [track] is as the list showed it, and `null`
 * while the dialog is closed. [playlistCount] is the one on opening (RN-13). [fileName] stays `null` until it is read,
 * or if it cannot be. [error] lasts until the file is asked to be deleted again.
 */
data class DeleteFileUiState(
    val track: TrackView? = null,
    val playlistCount: Int = 0,
    val fileName: String? = null,
    val isDeleting: Boolean = false,
    val error: DomainError? = null,
)
