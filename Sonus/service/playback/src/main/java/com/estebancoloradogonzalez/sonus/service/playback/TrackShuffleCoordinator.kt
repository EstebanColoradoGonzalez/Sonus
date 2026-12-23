package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Owns shuffle (US-019, `TRG-PLAY-08`), whatever surface it comes from: generates every random order and persists
 * it together with the mode, right away, through [SessionPersistenceCoordinator]. Both live in the [SkipEngine],
 * where the other coordinators read them. Confined to the main thread, like the engine.
 */
class TrackShuffleCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val session: SessionPersistenceCoordinator,
    private val scope: CoroutineScope,
    private val random: Random,
) {
    private val isEnabled: Boolean
        get() = engine.shuffledOrder != null

    /**
     * Turns shuffle on, with the current track first, or off, recovering the original order. Leaves what is
     * playing alone; a no-op without a session or when it already is as requested.
     */
    fun changeTo(isEnabled: Boolean) {
        if (engine.itemCount == 0 || this.isEnabled == isEnabled) {
            return
        }
        // During a burst the current track is still the one it started from (RN-09).
        apply(isEnabled, first = skips.displayedPoint.index)
    }

    /**
     * Whether the queue about to be loaded plays shuffled: always with [startShuffled]. [isSavedEnabled] only
     * applies to the first one: from then on the engine holds the mode, which may be more recent.
     */
    fun isEnabledForNewQueue(
        startShuffled: Boolean,
        isSavedEnabled: Boolean,
    ): Boolean = startShuffled || if (engine.itemCount == 0) isSavedEnabled else isEnabled

    /** The engine has just been loaded with a queue in its original order, starting at [startIndex]. */
    fun onQueueLoaded(
        startIndex: Int,
        isEnabled: Boolean,
    ) {
        if (isEnabled) {
            apply(isEnabled = true, first = startIndex)
        }
    }

    private fun apply(
        isEnabled: Boolean,
        first: Int,
    ) {
        engine.shuffledOrder = if (isEnabled) QueueOrder.shuffled(engine.itemCount, first, random) else null
        val order = engine.order
        scope.launch { session.persistShuffle(isEnabled, order) }
    }
}
