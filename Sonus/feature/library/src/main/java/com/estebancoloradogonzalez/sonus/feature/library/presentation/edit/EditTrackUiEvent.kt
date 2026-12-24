package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

/** What closes the form, once (coding-standards §4.2). */
sealed interface EditTrackUiEvent {
    /** The Listener leaves without saving. */
    data object Close : EditTrackUiEvent

    data object Saved : EditTrackUiEvent

    /** The track or its file is gone (Scenario 11). */
    data object TrackMissing : EditTrackUiEvent
}
