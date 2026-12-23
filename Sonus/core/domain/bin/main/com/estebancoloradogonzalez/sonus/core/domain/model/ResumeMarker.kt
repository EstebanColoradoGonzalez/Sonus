package com.estebancoloradogonzalez.sonus.core.domain.model

/** Listening point of a `PODCAST` track (`PlaybackProgress`, `[F-11]`): a bookmark, not a behavioral datum. */
data class ResumeMarker(
    val trackId: TrackId,
    val positionMs: Long,
)
