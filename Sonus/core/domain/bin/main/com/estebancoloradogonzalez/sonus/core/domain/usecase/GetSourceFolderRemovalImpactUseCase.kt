package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolderRemovalImpact
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.SourceFolderRepository
import javax.inject.Inject

/**
 * Computes the removal impact of a Source Folder for the confirmation dialog (US-006, `TRG-LIB-02`,
 * Invariant 5): how many tracks would be purged in cascade if the folder is removed, and how many playlists they are
 * in (US-034 Scenario 15).
 *
 * The Listener decides with real data before confirming (sovereignty, Invariant 3).
 */
class GetSourceFolderRemovalImpactUseCase
    @Inject
    constructor(
        private val sourceFolderRepository: SourceFolderRepository,
        private val playlistRepository: PlaylistRepository,
    ) {
        suspend operator fun invoke(folderId: FolderId): SourceFolderRemovalImpact =
            SourceFolderRemovalImpact(
                trackCount = sourceFolderRepository.countTracksUnder(folderId),
                playlistCount = playlistRepository.countWithTracksUnder(folderId),
            )
    }
