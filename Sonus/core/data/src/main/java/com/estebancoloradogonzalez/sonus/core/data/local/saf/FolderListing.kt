package com.estebancoloradogonzalez.sonus.core.data.local.saf

/**
 * The audio [files] found under a source folder. Only when it [isComplete], with every subfolder read and the folder
 * itself answering afterwards, does it prove that a file that is not here is gone (US-044 RN-07).
 */
data class FolderListing(
    val files: List<DiscoveredFile>,
    val isComplete: Boolean,
)
