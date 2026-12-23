package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * The persisted queue as the engine loaded it, in its original order. The engine knows its tracks by position,
 * but a track purged from the catalog leaves the persisted queue and shifts the ones after it, so positions are
 * matched through the identity of each `QueueItem`. Adding (US-020), removing (US-021) or
 * moving (US-022) a track shifts other positions too, so whoever waits before using one must take the [entries] first.
 * Main thread only.
 */
class LoadedQueue(
    private val activePlaybackDao: ActivePlaybackDao,
) {
    /** Every loaded position, or `null` before the first load. Never changes: each change makes another list. */
    var entries: List<LoadedEntry>? = null
        private set

    /** What is persisted, again whenever it changes. */
    val changes: Flow<List<ActivePlaybackItem>>
        get() = activePlaybackDao.observeActiveQueue().distinctUntilChanged()

    /** What is persisted now, ready to be loaded into the engine. */
    suspend fun persisted(): List<ActivePlaybackItem> = activePlaybackDao.activeQueue()

    /** The engine is loaded with [items], in this order. */
    fun onLoaded(items: List<ActivePlaybackItem>) {
        entries = items.map { LoadedEntry(it.queueItemId) }
    }

    /** The engine takes a new track at [index], still to be saved. */
    fun onInserted(index: Int): LoadedEntry {
        val current = entries.orEmpty()
        val added = LoadedEntry(queueItemId = null)
        entries = current.take(index) + added + current.drop(index)
        return added
    }

    /** The engine loses the track at [index]. Returns the entry it had. */
    fun onRemoved(index: Int): LoadedEntry? {
        val current = entries.orEmpty()
        entries = current.filterIndexed { position, _ -> position != index }
        return current.getOrNull(index)
    }

    /** The engine takes a track to another position as [move] says. */
    fun onMoved(move: QueueMove) {
        val others = entries.orEmpty().toMutableList()
        val moved = others.removeAt(move.from)
        entries = others.apply { add(move.to, moved) }
    }

    /** The engine is left without a queue. */
    fun onClosed() {
        entries = emptyList()
    }

    /** One item per position of [loaded]; `null` when its track is not in the persisted queue. */
    suspend fun items(loaded: List<LoadedEntry>? = entries): List<ActivePlaybackItem?> {
        val persisted = persisted()
        if (loaded == null) {
            return persisted
        }
        val itemsById = persisted.associateBy { it.queueItemId }
        return loaded.map { itemsById[it.queueItemId] }
    }

    /** Every loaded entry, in the given [order]; purged ones included. */
    fun entriesIn(order: QueueOrder): List<LoadedEntry> {
        val loaded = entries.orEmpty()
        return order.positions.mapNotNull(loaded::getOrNull)
    }

    suspend fun trackView(trackId: Long): TrackView? = activePlaybackDao.trackViewById(trackId)

    suspend fun isPodcast(trackId: Long): Boolean = trackView(trackId)?.contentType == ContentType.PODCAST
}
