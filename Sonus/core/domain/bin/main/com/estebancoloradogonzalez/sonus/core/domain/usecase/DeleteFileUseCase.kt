package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.LibraryCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.port.FileSystemGateway
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Deletes the file of a track from the device (US-038, `TRG-FILE-01`), only if it is confirmed (Invariant 5). */
class DeleteFileUseCase
    @Inject
    constructor(
        private val fileSystemGateway: FileSystemGateway,
    ) {
        suspend operator fun invoke(command: LibraryCommand.DeleteFile): OperationResult<Unit> =
            if (command.confirmed) {
                fileSystemGateway.delete(command.trackId)
            } else {
                OperationResult.Failure(DomainError.ConfirmationRequired)
            }
    }
