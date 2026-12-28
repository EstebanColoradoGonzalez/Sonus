package com.estebancoloradogonzalez.sonus.core.domain.model

/** Test Data Builder for [TrackView]. */
class TrackViewBuilder {
    private var hasEmbeddedArtwork = false
    private var id: TrackId = 1
    private var title: String? = "Eterna Soledad"
    private var availability = TrackAvailability.AVAILABLE

    fun withId(id: TrackId) = apply { this.id = id }

    fun withTitle(title: String?) = apply { this.title = title }

    fun withAvailability(availability: TrackAvailability) = apply { this.availability = availability }

    fun withEmbeddedArtwork(hasEmbeddedArtwork: Boolean) = apply { this.hasEmbeddedArtwork = hasEmbeddedArtwork }

    fun build() =
        TrackView(
            id = id,
            uri = "content://track/$id",
            title = title,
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
            availability = availability,
            fileLastModifiedMs = 7,
        )
}
