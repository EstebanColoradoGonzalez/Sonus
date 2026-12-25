package com.estebancoloradogonzalez.sonus.core.domain.model

/** Test Data Builder for [QueueTrackView]. */
class QueueTrackViewBuilder {
    private var hasEmbeddedArtwork = false

    fun withEmbeddedArtwork(hasEmbeddedArtwork: Boolean) = apply { this.hasEmbeddedArtwork = hasEmbeddedArtwork }

    fun build() =
        QueueTrackView(
            queueItemId = 100,
            title = "Eterna Soledad",
            artistName = "",
            availability = TrackAvailability.AVAILABLE,
            uri = "content://track/1",
            hasEmbeddedArtwork = hasEmbeddedArtwork,
            fileLastModifiedMs = 7,
        )
}
