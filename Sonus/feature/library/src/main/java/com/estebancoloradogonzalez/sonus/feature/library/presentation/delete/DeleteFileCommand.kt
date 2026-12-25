package com.estebancoloradogonzalez.sonus.feature.library.presentation.delete

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/** Intentions of the Listener over the dialog that confirms deleting the file of a track (US-038). */
sealed interface DeleteFileCommand {
    data class Open(val track: TrackView) : DeleteFileCommand

    data object Delete : DeleteFileCommand

    data object Cancel : DeleteFileCommand
}
