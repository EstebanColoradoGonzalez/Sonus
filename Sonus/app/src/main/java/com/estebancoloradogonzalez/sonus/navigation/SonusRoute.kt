package com.estebancoloradogonzalez.sonus.navigation

import com.estebancoloradogonzalez.sonus.feature.library.presentation.edit.EditTrackViewModel

/** Route identifiers for the Single-Activity navigation graph. */
internal object SonusRoute {
    const val ONBOARDING = "onboarding"
    const val SOURCE_FOLDERS = "source_folders"
    const val SCAN = "scan"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val SETTINGS_SOURCE_FOLDERS = "settings_source_folders"
    const val PLAYER = "player"
    const val QUEUE = "queue"
    const val EDIT_TRACK = "edit_track/{${EditTrackViewModel.ARG_TRACK_ID}}"

    /** Way to the form of [trackId] (US-031). */
    fun editTrack(trackId: Long): String = "edit_track/$trackId"

    /**
     * Whether [route] is one of the main screens: they show the mini-player and the scan overlay, and only they open
     * the full player. A touch that arrives once it is open must not open another one (US-023 RN-06).
     */
    fun isMain(route: String?): Boolean = route == LIBRARY || route == SETTINGS || route == SETTINGS_SOURCE_FOLDERS

    /** Whether [route] shows the active session, so it makes no sense once the system closed the app (US-025 RN-05). */
    fun isOfSession(route: String?): Boolean = route == PLAYER || route == QUEUE
}
