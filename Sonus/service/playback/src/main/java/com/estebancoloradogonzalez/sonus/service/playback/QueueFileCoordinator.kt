package com.estebancoloradogonzalez.sonus.service.playback

/**
 * Knows which files the engine holds, so they can be written while it plays (US-031 RN-09). Confined to the main
 * thread, like the engine.
 */
class QueueFileCoordinator(
    private val engine: SkipEngine,
    private val skips: TrackSkipCoordinator,
    private val loadedQueue: LoadedQueue,
) {
    /**
     * Whether [trackId] is the current track: the one that the surfaces show, or the one that a skip is preparing. A
     * stopped session has none, because stopping lets its file go.
     */
    fun isInUse(trackId: Long): Boolean {
        val isStopped = skips.closure.stoppedAt != null && !skips.isNavigating
        val current = listOf(engine.currentIndex, skips.displayedPoint.index).map(loadedQueue::trackIdAt)
        return engine.itemCount > 0 && !isStopped && trackId in current
    }

    /** What was read ahead of [trackId] no longer counts: its file at [uri] is opened again when its turn comes. */
    fun dropReadAhead(
        trackId: Long,
        uri: String,
    ) = loadedQueue.entries.orEmpty().indices
        .filter { it != engine.currentIndex && it < engine.itemCount && loadedQueue.trackIdAt(it) == trackId }
        .forEach { engine.reload(it, uri) }
}
