package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

/** What happens once in the form (coding-standards §4.2). All of them close it, but [ImageUnreadable]. */
sealed interface EditTrackUiEvent {
    /** The Listener leaves without saving. */
    data object Close : EditTrackUiEvent

    data object Saved : EditTrackUiEvent

    /** The track or its file is gone (Scenario 11). */
    data object TrackMissing : EditTrackUiEvent

    /** The image chosen cannot be opened, and the form stays as it was (US-043 Scenario 9). */
    data object ImageUnreadable : EditTrackUiEvent
}
