package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * What the Listener would lose by removing a source folder (`TRG-LIB-02`, Invariant 5): its tracks, and how many
 * playlists they would leave (US-034 Scenario 15).
 */
data class SourceFolderRemovalImpact(
    val trackCount: Int,
    val playlistCount: Int,
)
