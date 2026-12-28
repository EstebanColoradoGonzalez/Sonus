package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Owns every change of the repeat mode asked by the Listener (US-018, `TRG-PLAY-07`), whatever surface it comes from.
 * Playing something else also turns it off, when its queue is saved and loaded (US-041 RN-09). Persists the mode
 * right away through [SessionPersistenceCoordinator]. The mode lives in the [SkipEngine], where the other
 * coordinators read it when a track ends, fails or is left. Confined to the main thread, like the engine.
 */
class TrackRepeatCoordinator(
    private val engine: SkipEngine,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
) {
    /** Changes to [mode] without altering what is playing; a no-op without a session or when it is already on. */
    fun changeTo(mode: RepeatMode) {
        if (engine.itemCount == 0 || engine.repeatMode == mode) {
            return
        }
        engine.repeatMode = mode
        scope.launch { session.persistRepeatMode(mode) }
    }
}
