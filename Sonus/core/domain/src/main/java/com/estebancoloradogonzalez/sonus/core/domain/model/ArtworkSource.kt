package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Audio file that carries the artwork to show (`[F-5]`). [uri] does not change when the file does, so
 * [fileLastModifiedMs] tells one version of the image from another (US-040 Scenario 9).
 */
data class ArtworkSource(
    val uri: String,
    val fileLastModifiedMs: Long,
)

/** Its own artwork, never the one of another track (US-040 RN-01), or `null` when its file carries none. */
val TrackView.artwork: ArtworkSource?
    get() = ArtworkSource(uri, fileLastModifiedMs).takeIf { hasEmbeddedArtwork }

/** The same for a place of the queue. */
val QueueTrackView.artwork: ArtworkSource?
    get() = ArtworkSource(uri, fileLastModifiedMs).takeIf { hasEmbeddedArtwork }

/** The one of the track that stands for the album (US-040 RN-02), or `null` when none of its tracks carries any. */
val AlbumView.artwork: ArtworkSource?
    get() =
        artworkUri?.let { uri ->
            artworkFileLastModifiedMs?.let { ArtworkSource(uri, it) }
        }
