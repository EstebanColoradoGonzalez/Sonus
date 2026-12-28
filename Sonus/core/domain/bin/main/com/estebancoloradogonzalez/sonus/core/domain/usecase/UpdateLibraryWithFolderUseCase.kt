package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import javax.inject.Inject

/** Brings in the tracks of a source folder that has just been added (US-044 Scenario 5). */
class UpdateLibraryWithFolderUseCase
    @Inject
    constructor(
        private val libraryUpdates: LibraryUpdateCoordinator,
    ) {
        operator fun invoke(folderId: FolderId) = libraryUpdates.onFolderAdded(folderId)
    }
