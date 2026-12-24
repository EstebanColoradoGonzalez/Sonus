package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListAlbumsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListArtistsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListGenresUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListPlaylistsUseCase
import javax.inject.Inject

/** The lists other than tracks that [LibraryViewModel] observes, one per [BrowseDimension] that has its own. */
data class DimensionUseCases
    @Inject
    constructor(
        val listGenres: ListGenresUseCase,
        val listArtists: ListArtistsUseCase,
        val listAlbums: ListAlbumsUseCase,
        val listPlaylists: ListPlaylistsUseCase,
    )
