package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackAvailabilityRepository
import kotlinx.coroutines.delay

/** Marks the tracks of [queue]. A failed track is taken as damaged unless the test says otherwise. */
class FakeTrackAvailabilityRepository(
    private val queue: FakeActivePlaybackDao,
) : TrackAvailabilityRepository {
    /** Tracks whose file is gone. */
    var missing: Set<Long> = emptySet()

    /** Tracks that fail for a cause that proves nothing. */
    var doubtful: Set<Long> = emptySet()

    /** Whether the marks can be saved. */
    var canSave: Boolean = true

    /** How long finding out the cause takes. */
    var checkMs: Long = 0

    /** Every failure told, as `trackId to isDamaged`. */
    var registered: List<Pair<Long, Boolean>> = emptyList()
        private set

    override suspend fun registerFailure(
        trackId: Long,
        isDamaged: Boolean,
    ): TrackAvailability {
        registered += trackId to isDamaged
        delay(checkMs)
        val cause =
            when (trackId) {
                in missing -> TrackAvailability.MISSING
                in doubtful -> TrackAvailability.AVAILABLE
                else -> TrackAvailability.UNSUPPORTED
            }
        if (canSave && cause != TrackAvailability.AVAILABLE) {
            queue.mark(trackId, cause)
        }
        return cause
    }
}
