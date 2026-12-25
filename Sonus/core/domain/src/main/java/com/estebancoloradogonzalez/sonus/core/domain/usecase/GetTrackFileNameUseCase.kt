package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.FileSystemGateway
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Tells the name of the file of a track, or `null` when the storage does not tell it (US-038 Scenario 2). */
class GetTrackFileNameUseCase
    @Inject
    constructor(
        private val fileSystemGateway: FileSystemGateway,
    ) {
        suspend operator fun invoke(trackId: TrackId): OperationResult<String?> = fileSystemGateway.fileNameOf(trackId)
    }
