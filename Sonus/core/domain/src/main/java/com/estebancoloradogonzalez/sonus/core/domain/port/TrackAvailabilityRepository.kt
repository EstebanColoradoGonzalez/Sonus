package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Port that keeps what is known about whether each track can be played, once playing it fails (US-029 RN-03). */
interface TrackAvailabilityRepository {
    /**
     * The track [trackId] could not be played. [isDamaged] tells that its file was read but cannot be decoded;
     * otherwise its absence is checked here. Returns the cause: `UNSUPPORTED` or `MISSING`, which mark the track, or
     * `AVAILABLE` when nothing proves that the file is damaged or gone, which leaves it as it was. A mark that cannot
     * be saved is lost, but its cause is returned all the same.
     */
    suspend fun registerFailure(
        trackId: TrackId,
        isDamaged: Boolean,
    ): TrackAvailability
}
