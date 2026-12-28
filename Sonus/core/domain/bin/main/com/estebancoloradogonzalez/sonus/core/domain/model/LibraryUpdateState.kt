package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * What the automatic update of the library is doing (US-044). It is not a [ScanState]: nothing covers the screen
 * because of it, and its failures are never told.
 *
 * [addedFolderIds] are the source folders just added whose tracks are not in the library yet, and [unreadFolderIds] the
 * ones that could not be read since they were added.
 */
data class LibraryUpdateState(
    val isWorking: Boolean = false,
    val addedFolderIds: Set<FolderId> = emptySet(),
    val unreadFolderIds: Set<FolderId> = emptySet(),
) {
    val isUpdating: Boolean get() = isWorking || addedFolderIds.isNotEmpty()
}
