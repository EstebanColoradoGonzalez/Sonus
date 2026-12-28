package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField

/** Intentions of the Listener over the form of a track (channel C1, US-031). */
sealed interface EditTrackCommand {
    data class ChangeTag(val field: TagField, val text: String) : EditTrackCommand

    data class ChangeType(val contentType: ContentType) : EditTrackCommand

    /** Writes in the form the free number that is offered (US-042 Scenario 2). */
    data object UseFreeNumber : EditTrackCommand

    /** Shows all the other tracks of the album, or only the first ones again (US-042 Scenario 7). */
    data object ToggleAlbumTracks : EditTrackCommand

    data object Save : EditTrackCommand

    /** Goes back, asking first when there are changes (Scenario 7). */
    data object Leave : EditTrackCommand

    data object KeepEditing : EditTrackCommand

    data object Discard : EditTrackCommand
}
