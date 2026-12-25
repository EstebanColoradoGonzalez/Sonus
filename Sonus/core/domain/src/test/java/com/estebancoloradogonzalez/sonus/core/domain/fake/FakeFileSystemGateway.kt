package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.FileSystemGateway
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/** In-memory [FileSystemGateway]. Deleting a file returns [result]; [deleted] is what was asked for. */
class FakeFileSystemGateway(
    private val result: OperationResult<Unit> = OperationResult.Success(Unit),
) : FileSystemGateway {
    private val _deleted = mutableListOf<TrackId>()

    /** The track of each file that was asked to be deleted. */
    val deleted: List<TrackId> = _deleted

    override suspend fun fileNameOf(trackId: TrackId): OperationResult<String?> = OperationResult.Success(null)

    override suspend fun delete(trackId: TrackId): OperationResult<Unit> {
        _deleted += trackId
        return result
    }
}
