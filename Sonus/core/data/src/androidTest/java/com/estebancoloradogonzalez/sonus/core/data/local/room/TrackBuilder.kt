package com.estebancoloradogonzalez.sonus.core.data.local.room

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/** Test Data Builder for [Track], with no metadata by default. */
class TrackBuilder {
    private var id: Long = 0
    private var title: String? = "A"
    private var artistId: Long = 1
    private var albumId: Long = 1
    private var genreId: Long = 1
    private var sourceFolderId: Long = 1
    private var contentType: ContentType = ContentType.MUSIC
    private var availability: TrackAvailability = TrackAvailability.AVAILABLE
    private var trackNumber: Int? = null
    private var hasEmbeddedArtwork: Boolean = false
    private var dateAddedMs: Long = 1

    /** Its file is also named like that, instead of like its title. */
    fun withId(id: Long) = apply { this.id = id }

    /** Its file is also named like that, unless it has an id. */
    fun withTitle(title: String?) = apply { this.title = title }

    fun withArtistId(artistId: Long) = apply { this.artistId = artistId }

    fun withAlbumId(albumId: Long) = apply { this.albumId = albumId }

    fun withGenreId(genreId: Long) = apply { this.genreId = genreId }

    fun withSourceFolderId(sourceFolderId: Long) = apply { this.sourceFolderId = sourceFolderId }

    fun withContentType(contentType: ContentType) = apply { this.contentType = contentType }

    fun withAvailability(availability: TrackAvailability) = apply { this.availability = availability }

    fun withTrackNumber(trackNumber: Int?) = apply { this.trackNumber = trackNumber }

    fun withEmbeddedArtwork() = apply { this.hasEmbeddedArtwork = true }

    fun withDateAddedMs(dateAddedMs: Long) = apply { this.dateAddedMs = dateAddedMs }

    fun build(): Track =
        Track(
            id = id,
            uri = "content://doc/${if (id == 0L) title else id}",
            title = title,
            artistId = artistId,
            albumId = albumId,
            genreId = genreId,
            sourceFolderId = sourceFolderId,
            contentType = contentType,
            trackNumber = trackNumber,
            releaseYear = null,
            durationMs = 1_000,
            hasEmbeddedArtwork = hasEmbeddedArtwork,
            availability = availability,
            fileLastModifiedMs = 1,
            dateAddedMs = dateAddedMs,
        )
}
