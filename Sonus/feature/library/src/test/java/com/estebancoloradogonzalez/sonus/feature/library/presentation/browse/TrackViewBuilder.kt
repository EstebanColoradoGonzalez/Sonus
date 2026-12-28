package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/** Test Data Builder for [TrackView]. */
class TrackViewBuilder {
    private var id: TrackId = 40
    private var availability: TrackAvailability = TrackAvailability.AVAILABLE
    private var hasEmbeddedArtwork = false

    fun withEmbeddedArtwork(hasEmbeddedArtwork: Boolean) = apply { this.hasEmbeddedArtwork = hasEmbeddedArtwork }

    fun withId(id: TrackId) = apply { this.id = id }

    fun withAvailability(availability: TrackAvailability) = apply { this.availability = availability }

    fun build(): TrackView =
        TrackView(
            id = id,
            uri = "content://doc/$id",
            title = "Track $id",
            artistId = 1,
            artistName = "",
            albumId = 1,
            albumName = "",
            genreId = 1,
            genreName = "",
            contentType = ContentType.MUSIC,
            trackNumber = null,
            durationMs = 1_000,
            hasEmbeddedArtwork = hasEmbeddedArtwork,
            availability = availability,
            fileLastModifiedMs = 1,
        )
}
