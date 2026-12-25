package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Takes a track out of the library and out of the Playback Engine as a single change (US-038 RN-09, RN-10). */
interface TrackWithdrawal {
    /**
     * Runs [purge], which deletes [trackId] from the library, and then takes all its copies out of the queue that is
     * loaded, if any. No queue is loaded or changed meanwhile. If [purge] throws, the engine is not touched.
     */
    suspend fun withdraw(
        trackId: TrackId,
        purge: suspend () -> Unit,
    )
}
