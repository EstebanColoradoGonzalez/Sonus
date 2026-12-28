package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackTypeRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** In-memory [TrackTypeRepository] that records the types it was asked to change. */
class FakeTrackTypeRepository(
    private val changeResult: OperationResult<Unit> = OperationResult.Success(Unit),
) : TrackTypeRepository {
    var changes: List<Pair<TrackId, ContentType>> = emptyList()
        private set
    var pending: Set<TrackId> = emptySet()

    override suspend fun change(
        trackId: TrackId,
        contentType: ContentType,
    ): OperationResult<Unit> {
        changes += trackId to contentType
        return changeResult
    }

    override suspend fun pendingTrackIds(): Set<TrackId> = pending

    override fun observeFileState(trackId: TrackId): Flow<TypeFileState> = flowOf(TypeFileState.UP_TO_DATE)
}
