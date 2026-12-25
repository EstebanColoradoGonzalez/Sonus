package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.LibraryCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Test Data Builder for [LibraryCommand.DeleteFile], confirmed by default. */
class DeleteFileBuilder {
    private var trackId: TrackId = 1
    private var confirmed: Boolean = true

    fun withTrackId(trackId: TrackId) = apply { this.trackId = trackId }

    fun withConfirmed(confirmed: Boolean) = apply { this.confirmed = confirmed }

    fun build(): LibraryCommand.DeleteFile = LibraryCommand.DeleteFile(trackId, confirmed)
}
