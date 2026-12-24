package com.estebancoloradogonzalez.sonus.core.data.local.room

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/** Test Data Builder for [Track], with no metadata by default. */
class TrackBuilder {
    private var title: String = "A"
    private var artistId: Long = 1
    private var sourceFolderId: Long = 1
    private var contentType: ContentType = ContentType.MUSIC
    private var availability: TrackAvailability = TrackAvailability.AVAILABLE

    /** Its file is also named like that. */
    fun withTitle(title: String) = apply { this.title = title }

    fun withArtistId(artistId: Long) = apply { this.artistId = artistId }

    fun withSourceFolderId(sourceFolderId: Long) = apply { this.sourceFolderId = sourceFolderId }

    fun withContentType(contentType: ContentType) = apply { this.contentType = contentType }

    fun withAvailability(availability: TrackAvailability) = apply { this.availability = availability }

    fun build(): Track =
        Track(
            uri = "content://doc/$title",
            title = title,
            artistId = artistId,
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
