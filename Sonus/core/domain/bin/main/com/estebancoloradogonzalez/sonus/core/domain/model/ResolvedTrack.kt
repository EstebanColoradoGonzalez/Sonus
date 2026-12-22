package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * A track of a [PlaybackSource] resolved in its base sequential order, carrying just what the queue
 * builder needs (`TRG-PLAY-01`): its identity, its playability and its content type. The queue keeps
 * every resolved track — including [TrackAvailability.UNSUPPORTED] — and only [TrackAvailability.AVAILABLE]
 * ones are ever played; the rest are skipped when reached (Invariant 6 / [RF-09]). `MISSING` tracks are
 * excluded upstream by the resolver (Invariant 2).
 */
data class ResolvedTrack(
    val trackId: TrackId,
    val availability: TrackAvailability,
    val contentType: ContentType,
)
