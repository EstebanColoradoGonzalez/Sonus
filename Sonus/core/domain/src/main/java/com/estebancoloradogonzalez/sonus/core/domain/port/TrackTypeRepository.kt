package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Port to the type of the tracks, which the library has first and their files take afterwards (US-046). The files are
 * written by [MetadataEditor.writePendingType].
 */
interface TrackTypeRepository {
    /**
     * Changes the type of [trackId] in the library, and remembers that its file must take it if its format allows it.
     * Fails with `EntityNotFound` when the track left the library.
     */
    suspend fun change(
        trackId: TrackId,
        contentType: ContentType,
    ): OperationResult<Unit>

    /** The tracks whose file has not taken their type yet. Forgets the ones that left the library (RN-07). */
    suspend fun pendingTrackIds(): Set<TrackId>

    fun observeFileState(trackId: TrackId): Flow<TypeFileState>
}
