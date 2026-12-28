package com.estebancoloradogonzalez.sonus.core.data

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/** Test Data Builder for [Track], with no metadata by default. */
class TrackBuilder {
    private var id = 0L
    private var uri = "content://doc/A"
    private var sourceFolderId = 1L
    private var contentType = ContentType.MUSIC
    private var availability: TrackAvailability = TrackAvailability.AVAILABLE

    fun withId(id: Long) = apply { this.id = id }

    fun withUri(uri: String) = apply { this.uri = uri }

    fun withSourceFolderId(sourceFolderId: Long) = apply { this.sourceFolderId = sourceFolderId }

    fun withContentType(contentType: ContentType) = apply { this.contentType = contentType }

    fun withAvailability(availability: TrackAvailability) = apply { this.availability = availability }

    fun build(): Track =
        Track(
            id = id,
            uri = uri,
            title = "A",
            artistId = 1,
            albumId = 1,
            genreId = 1,
            sourceFolderId = sourceFolderId,
            contentType = contentType,
            trackNumber = null,
            releaseYear = null,
            durationMs = 1_000,
            hasEmbeddedArtwork = false,
            availability = availability,
            fileLastModifiedMs = 1,
            dateAddedMs = 1,
        )
}
