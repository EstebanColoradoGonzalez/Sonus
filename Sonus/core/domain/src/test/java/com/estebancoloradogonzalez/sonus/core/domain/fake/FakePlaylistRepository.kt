package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [PlaylistRepository]. [result] is what creating a playlist returns, and [created] what was asked for. */
class FakePlaylistRepository(
    playlists: List<PlaylistView> = emptyList(),
    private val result: OperationResult<PlaylistId> = OperationResult.Success(1),
) : PlaylistRepository {
    private val stored = MutableStateFlow(playlists)

    private val _created = mutableListOf<Pair<String, Long>>()

    /** Name and moment of creation of each one. */
    val created: List<Pair<String, Long>> = _created

    override fun observeAll(): Flow<List<PlaylistView>> = stored

    override suspend fun create(
        name: String,
        createdAtMs: Long,
    ): OperationResult<PlaylistId> {
        _created += name to createdAtMs
        when (result) {
            is OperationResult.Success -> stored.update { it + PlaylistView(result.data, name) }
            is OperationResult.Failure -> Unit
        }
        return result
    }
}
