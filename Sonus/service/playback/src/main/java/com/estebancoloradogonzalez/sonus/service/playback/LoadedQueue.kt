package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/**
 * The persisted queue as the engine loaded it. The engine knows its tracks by position, but a track purged
 * from the catalog leaves the persisted queue and shifts the ones after it, so positions are matched through
 * the identity of each `QueueItem`. Main thread only.
 */
class LoadedQueue(
    private val activePlaybackDao: ActivePlaybackDao,
) {
    private var loadedIds: List<Long>? = null

    /** What is persisted now, ready to be loaded into the engine. */
    suspend fun persisted(): List<ActivePlaybackItem> = activePlaybackDao.activeQueue()

    /** The engine is loaded with [items], in this order. */
    fun onLoaded(items: List<ActivePlaybackItem>) {
        loadedIds = items.map { it.queueItemId }
    }

    /** One entry per engine position; `null` when its track is no longer in the queue. */
    suspend fun items(): List<ActivePlaybackItem?> {
        val persisted = persisted()
        val ids = loadedIds ?: return persisted
        val itemsById = persisted.associateBy { it.queueItemId }
        return ids.map { itemsById[it] }
    }

    suspend fun trackView(trackId: Long): TrackView? = activePlaybackDao.trackViewById(trackId)
}
