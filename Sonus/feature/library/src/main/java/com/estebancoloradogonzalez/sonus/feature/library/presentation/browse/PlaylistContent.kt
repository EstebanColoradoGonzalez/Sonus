package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Tracks of the playlist of [node] that match [filter], or all of them without it. A search also looks at the whole
 * playlist, which is the one that is played (US-034 RN-08).
 */
internal fun BrowseCatalogUseCase.playlistContent(
    node: LibraryNode.PlaylistTracks,
    filter: String?,
    sort: TrackSort,
): Flow<LibraryContent> {
    val all = this(node.toBrowseQuery(textFilter = null, sort))
    return if (filter == null) {
        all.map { LibraryContent.PlaylistTracks(node.playlistId, it, isPlaylistEmpty = it.isEmpty()) }
    } else {
        combine(this(node.toBrowseQuery(filter, sort)), all) { found, tracks ->
            LibraryContent.PlaylistTracks(
                node.playlistId,
                found,
                isPlaylistEmpty = tracks.isEmpty(),
                isSearchResult = true,
            )
        }
    }
}
