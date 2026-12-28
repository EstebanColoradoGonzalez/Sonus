package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

/**
 * Immutable UI state of the post-onboarding Source Folders management screen (US-005).
 *
 * [isUpdating] tells that the tracks of a folder just added are being brought into the library, and [unreadFolders] are
 * the names of the ones that could not be read since they were added (US-044 Scenario 5).
 */
data class SettingsSourceFoldersUiState(
    val folders: List<SourceFolderUi> = emptyList(),
    val isUpdating: Boolean = false,
    val unreadFolders: List<String> = emptyList(),
    val pendingRemoval: PendingRemovalUi? = null,
)

/** Presentation projection of a registered folder: only what the list renders. */
data class SourceFolderUi(
    val id: Long,
    val displayPath: String,
)

/**
 * Durable state of the removal confirmation dialog (US-006, Invariant 5). Non-null while the dialog
 * is visible, so it survives recomposition; the ViewModel clears it on confirm or dismiss.
 *
 * [trackCount] is the cascade impact shown to the Listener, and [playlistCount] how many playlists those tracks leave
 * (US-034 Scenario 15); [isLastFolder] warns that confirming leaves the library empty (AC8).
 */
data class PendingRemovalUi(
    val id: Long,
    val displayPath: String,
    val trackCount: Int,
    val playlistCount: Int,
    val isLastFolder: Boolean,
)
