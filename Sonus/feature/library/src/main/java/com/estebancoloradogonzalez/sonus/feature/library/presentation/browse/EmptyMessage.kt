package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.feature.library.R

/** What is told instead of a list without rows. The playlists do not depend on the library having tracks. */
internal fun LibraryUiState.emptyMessageRes(): Int =
    when {
        isSearchActive -> R.string.library_search_empty
        isCatalogEmpty && isUpdating && selectedDimension != BrowseDimension.PLAYLISTS -> R.string.library_updating
        isCatalogEmpty && selectedDimension != BrowseDimension.PLAYLISTS -> R.string.library_empty_catalog
        else -> content.emptyMessageRes(isTab = contentNode is LibraryNode.Root)
    }

/**
 * With tracks in the library, the tab of genres, artists or albums is only empty when none has a type yet (US-041
 * Scenario 13).
 */
private fun LibraryContent.emptyMessageRes(isTab: Boolean): Int =
    when (this) {
        is LibraryContent.Genres -> R.string.library_empty_nothing_defined
        is LibraryContent.Artists ->
            if (isTab) R.string.library_empty_nothing_defined else R.string.library_empty_artists
        is LibraryContent.Albums ->
            if (isTab) R.string.library_empty_nothing_defined else R.string.library_empty_albums
        is LibraryContent.Playlists -> R.string.library_empty_playlists
        is LibraryContent.Tracks ->
            if (source.isUndefinedOnes) R.string.library_empty_undefined else R.string.library_empty_tracks
        is LibraryContent.PlaylistTracks -> R.string.library_empty_playlist
    }

private val PlaybackSource?.isUndefinedOnes: Boolean
    get() = this is PlaybackSource.Library && contentType == ContentType.UNKNOWN
