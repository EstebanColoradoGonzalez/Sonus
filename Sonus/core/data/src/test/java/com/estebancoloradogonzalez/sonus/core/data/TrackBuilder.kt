package com.estebancoloradogonzalez.sonus.core.data

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/** Test Data Builder for [Track], with no metadata by default. */
class TrackBuilder {
    private var availability: TrackAvailability = TrackAvailability.AVAILABLE

    fun withAvailability(availability: TrackAvailability) = apply { this.availability = availability }

    fun build(): Track =
        Track(
            uri = "content://doc/A",
            title = "A",
            artistId = 1,
            albumId = 1,
            genreId = 1,
            sourceFolderId = 1,
            contentType = ContentType.MUSIC,
            trackNumber = null,
            releaseYear = null,
            durationMs = 1_000,
            hasEmbeddedArtwork = false,
            availability = availability,
            fileLastModifiedMs = 1,
            dateAddedMs = 1,
        )
}
