package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/** Test Data Builder of [TrackView] (coding-standards §5.3). */
class TrackViewBuilder {
    private var title: String? = "Mi Primer Día Sin Ti"
    private var artistName = "Enanitos Verdes"
    private var hasEmbeddedArtwork = false

    fun withTitle(title: String?) = apply { this.title = title }

    fun withArtistName(artistName: String) = apply { this.artistName = artistName }

    fun withEmbeddedArtwork() = apply { this.hasEmbeddedArtwork = true }

    fun build() =
        TrackView(
            id = 2,
            uri = "content://track/2",
            title = title,
            artistId = 20,
            artistName = artistName,
            albumId = 30,
            albumName = "Big Bang",
            genreId = 10,
            genreName = "Rock",
            contentType = ContentType.MUSIC,
            trackNumber = 2,
            durationMs = 240_000,
            hasEmbeddedArtwork = hasEmbeddedArtwork,
            availability = TrackAvailability.AVAILABLE,
            fileLastModifiedMs = 7,
        )
}
