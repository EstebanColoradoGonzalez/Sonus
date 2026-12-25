package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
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
@Suppress("TooManyFunctions") // One function per change of the queue and per question about it.
class LoadedQueue(
    private val activePlaybackDao: ActivePlaybackDao,
) {
    /** Every loaded position, or `null` before the first load. Never changes: each change makes another list. */
    var entries: List<LoadedEntry>? = null
        private set

    /** Listening point of every `PODCAST` that has one, by track. The saved one prevails when a track starts. */
    private var listeningPoints: Map<Long, Long> = emptyMap()

    /**
     * The tracks marked as not playable (US-029 RN-05), with their file. Never changes: each mark makes another map,
     * because the engine also asks from the thread that opens the files.
     */
    @Volatile
    private var unplayable: Map<Long, String> = emptyMap()

    /** Every position whose track is marked as not playable. */
    val unplayableIndexes: Set<Int>
        get() = entries.orEmpty().indices.filter { entries.orEmpty()[it].trackId in unplayable }.toSet()

    /** What is persisted, again whenever it changes. */
    val changes: Flow<List<ActivePlaybackItem>>
        get() = activePlaybackDao.observeActiveQueue().distinctUntilChanged()

    /** What is persisted now, ready to be loaded into the engine. */
    suspend fun persisted(): List<ActivePlaybackItem> = activePlaybackDao.activeQueue()

    /** The engine is loaded with [items], in this order. */
    fun onLoaded(items: List<ActivePlaybackItem>) {
        entries = items.map { LoadedEntry(it.trackId, it.queueItemId) }
        unplayable = items.unplayable()
    }

    /** The engine takes the track [trackId] at [index], still to be saved. */
    fun onInserted(
        index: Int,
        trackId: Long,
    ): LoadedEntry {
        val current = entries.orEmpty()
        val added = LoadedEntry(trackId, queueItemId = null)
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

    /** Keeps the listening points up to date for as long as it runs, calling [onChanged] after each change. */
    suspend fun followListeningPoints(onChanged: () -> Unit) =
        activePlaybackDao.observeListeningPoints().distinctUntilChanged().collect { markers ->
            listeningPoints = markers.associate { it.trackId to it.positionMs }
            onChanged()
        }

    /** Keeps the marked tracks up to date for as long as it runs, calling [onChanged] after each change. */
    suspend fun followAvailability(onChanged: () -> Unit) =
        changes.collect { items ->
            unplayable = items.unplayable()
            onChanged()
        }

    private fun List<ActivePlaybackItem>.unplayable(): Map<Long, String> =
        filter { it.availability != TrackAvailability.AVAILABLE }.associate { it.trackId to it.uri }

    fun isUnplayable(trackId: Long): Boolean = trackId in unplayable

    /** The same for the file at [uri]. It may be called from any thread. */
    fun isUnplayableFile(uri: String): Boolean = uri in unplayable.values

    /** Listening point of the track at [index], or `null` when it starts from the beginning. */
    fun listeningPointAt(index: Int): Long? = trackIdAt(index)?.let(listeningPoints::get)?.takeIf { it > 0 }

    /** The track [trackId] was heard to its end. */
    fun forgetListeningPoint(trackId: Long) {
        listeningPoints = listeningPoints - trackId
    }

    fun trackIdAt(index: Int): Long? = entries.orEmpty().getOrNull(index)?.trackId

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

    /** What the library says of the track [trackId], again whenever it changes; `null` once it is not there. */
    fun trackViews(trackId: Long): Flow<TrackView?> = activePlaybackDao.observeTrackView(trackId).distinctUntilChanged()

    suspend fun isPodcast(trackId: Long): Boolean = trackView(trackId)?.contentType == ContentType.PODCAST
}
