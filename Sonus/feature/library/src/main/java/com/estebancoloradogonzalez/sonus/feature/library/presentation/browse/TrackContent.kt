package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Tracks of the level of [node] that match [filter], or all of them without it, with what is played by tapping one: all
 * of them, whatever the search shows (US-041 Scenario 7).
 */
internal fun BrowseCatalogUseCase.trackContent(
    node: LibraryNode,
    filter: String?,
    sort: TrackSort,
): Flow<LibraryContent> =
    this(node.toBrowseQuery(filter, sort)).map { LibraryContent.Tracks(it, node.trackSource(sort)) }
