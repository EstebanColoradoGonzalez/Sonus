package com.estebancoloradogonzalez.sonus.core.domain.model

/** Test Data Builder for [AlbumView]. */
class AlbumViewBuilder {
    private var artworkUri: String? = null

    fun withArtworkUri(artworkUri: String?) = apply { this.artworkUri = artworkUri }

    fun build() =
        AlbumView(
            id = 3,
            name = "Big Bang",
            artistId = 2,
            artistName = "Enanitos Verdes",
            artworkUri = artworkUri,
            artworkFileLastModifiedMs = artworkUri?.let { 7 },
            trackCount = 3,
        )
}
