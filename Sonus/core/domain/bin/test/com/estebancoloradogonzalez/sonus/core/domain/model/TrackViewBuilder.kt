package com.estebancoloradogonzalez.sonus.core.domain.model

/** Test Data Builder for [TrackView]. */
class TrackViewBuilder {
    private var hasEmbeddedArtwork = false

    fun withEmbeddedArtwork(hasEmbeddedArtwork: Boolean) = apply { this.hasEmbeddedArtwork = hasEmbeddedArtwork }

    fun build() =
        TrackView(
            id = 1,
            uri = "content://track/1",
            title = "Eterna Soledad",
            artistId = 2,
            artistName = "Enanitos Verdes",
            albumId = 3,
            albumName = "Big Bang",
            genreId = 1,
            genreName = "",
            contentType = ContentType.MUSIC,
            trackNumber = 3,
            durationMs = 1_000,
            hasEmbeddedArtwork = hasEmbeddedArtwork,
            availability = TrackAvailability.AVAILABLE,
            fileLastModifiedMs = 7,
        )
}
