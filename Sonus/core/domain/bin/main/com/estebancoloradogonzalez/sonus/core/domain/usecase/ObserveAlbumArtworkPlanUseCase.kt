package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.toArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.port.CatalogBrowseRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * What changing the artwork of an album, or removing it, would do right now with each of the tracks seen in it,
 * whatever the search shows (US-043 RN-08). It follows the library and the player.
 */
class ObserveAlbumArtworkPlanUseCase
    @Inject
    constructor(
        private val catalogBrowseRepository: CatalogBrowseRepository,
        private val playbackController: PlaybackController,
        private val metadataEditor: MetadataEditor,
    ) {
        operator fun invoke(
            albumId: Long,
            isRemoval: Boolean,
        ): Flow<AlbumArtworkPlan> =
            flow {
                // The format of a file is only read once: it does not depend on what is playing.
                val formats = mutableMapOf<String, Boolean>()
                val tracks =
                    catalogBrowseRepository.browse(BrowseQuery(albumId = albumId)).map { tracks ->
                        val uris = tracks.map { it.uri }
                        tracks to uris.filter { formats.getOrPut(it) { metadataEditor.isEditable(it) } }.toSet()
                    }
                val trackInPlayerId = playbackController.observeNowPlaying().map { it.trackInPlayerId }
                emitAll(
                    combine(tracks, trackInPlayerId.distinctUntilChanged()) { (tracks, editableUris), current ->
                        tracks.toArtworkPlan(isRemoval, current, editableUris)
                    }.distinctUntilChanged(),
                )
            }
    }
