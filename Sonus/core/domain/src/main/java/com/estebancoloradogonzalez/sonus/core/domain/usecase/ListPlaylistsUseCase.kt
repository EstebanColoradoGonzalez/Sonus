package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.sortedByName
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Observes the playlists in alphabetical order (US-032 RN-04). */
class ListPlaylistsUseCase
    @Inject
    constructor(
        private val playlistRepository: PlaylistRepository,
    ) {
        operator fun invoke(): Flow<List<PlaylistView>> = playlistRepository.observeAll().map { it.sortedByName() }
    }
