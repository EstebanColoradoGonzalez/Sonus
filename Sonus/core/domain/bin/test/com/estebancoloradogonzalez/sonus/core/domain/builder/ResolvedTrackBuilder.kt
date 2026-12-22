package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/**
 * Test Data Builder for [ResolvedTrack] with valid defaults (coding-standards §5.3): an `AVAILABLE`
 * `MUSIC` track. Only the fields relevant to a scenario are overridden.
 */
class ResolvedTrackBuilder {
    private var trackId: Long = 1L
    private var availability: TrackAvailability = TrackAvailability.AVAILABLE
    private var contentType: ContentType = ContentType.MUSIC

    fun withTrackId(trackId: Long): ResolvedTrackBuilder = apply { this.trackId = trackId }

    fun withAvailability(availability: TrackAvailability): ResolvedTrackBuilder =
        apply { this.availability = availability }

    fun withContentType(contentType: ContentType): ResolvedTrackBuilder = apply { this.contentType = contentType }

    fun build(): ResolvedTrack =
        ResolvedTrack(
            trackId = trackId,
            availability = availability,
            contentType = contentType,
        )
}
