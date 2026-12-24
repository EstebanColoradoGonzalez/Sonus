package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow

/** Port for the playlists of the Listener ([RF-05], blueprint §4). Implemented over Room in `:core:data`. */
interface PlaylistRepository {
    /** Every playlist, from the oldest to the newest. Emits again on any change. */
    fun observeAll(): Flow<List<PlaylistView>>

    /** Adds an empty playlist. Nothing is created when it returns a failure (US-032 Scenario 8). */
    suspend fun create(
        name: String,
        createdAtMs: Long,
    ): OperationResult<PlaylistId>

    /** Changes the name of a playlist, and nothing else. It keeps the one it had when it fails (US-033 Scenario 9). */
    suspend fun rename(
        playlistId: PlaylistId,
        newName: String,
        updatedAtMs: Long,
    ): OperationResult<Unit>
}
