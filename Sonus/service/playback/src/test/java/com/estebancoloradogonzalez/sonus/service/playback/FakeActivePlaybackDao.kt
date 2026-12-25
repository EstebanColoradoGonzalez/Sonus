package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedQueueTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory queue: position `i` holds the track `i + 1` in the queue item `100 + i`. The tracks added later are the
 * ones of [library], from `201` on, and come after them in the persisted list.
 */
class FakeActivePlaybackDao(
    private val contentTypes: List<ContentType>,
    unsupported: Set<Int> = emptySet(),
    private val library: List<ContentType> = emptyList(),
) : ActivePlaybackDao {
    val size: Int = contentTypes.size

    /** Positions whose track was purged from the catalog, so it left the persisted queue. */
    var purged: Set<Int> = emptySet()

    /** Tracks that were purged from the catalog, whatever their position. */
    var purgedTracks: Set<Long> = emptySet()

    /** Positions that hold the same track as another one, as `position to the other`. */
    var copies: Map<Int, Int> = emptyMap()

    /** What the catalog says about each track that cannot be played. */
    private val marks =
        MutableStateFlow(unsupported.associate { trackId(it) to TrackAvailability.UNSUPPORTED })

    /** Version of the file of each track that has changed since the start, and of the catalog itself. */
    private val fileVersions = MutableStateFlow<Map<Long, Long>>(emptyMap())
    private val purges = MutableStateFlow(0)

    /** Items added to the queue. */
    var added: List<ActivePlaybackItem> = emptyList()

    /** Items removed from the queue. */
    var removedItems: Set<Long> = emptySet()

    /** What the database emits as the listening points. */
    var listeningPoints: Flow<List<ResumeMarker>> = emptyFlow()

    override fun observeListeningPoints(): Flow<List<ResumeMarker>> = listeningPoints

    /** The engine only reads the queue in its original order. */
    override fun observeQueueTracks(): Flow<List<QueueTrackView>> = emptyFlow()

    /** A scan finds that the file of [trackId] is another version. */
    fun changeFile(
        trackId: Long,
        fileLastModifiedMs: Long,
    ) = fileVersions.update { it + (trackId to fileLastModifiedMs) }

    override fun observeTrackView(trackId: Long): Flow<TrackView?> =
        combine(fileVersions, purges) { _, _ -> trackViewById(trackId) }

    override fun observeActiveQueue(): Flow<List<ActivePlaybackItem>> = marks.map { activeQueue() }

    /** The track leaves the library, and all its places leave the persisted queue with it. */
    fun purgeTrack(trackId: Long) {
        purged = purged + contentTypes.indices.filter { trackAt(it) == trackId }
        purgedTracks = purgedTracks + trackId
        purges.update { it + 1 }
    }

    /** The catalog says from now on that [trackId] is [availability]. */
    fun mark(
        trackId: Long,
        availability: TrackAvailability,
    ) = marks.update { it + (trackId to availability) }

    fun availabilityOf(trackId: Long): TrackAvailability = marks.value[trackId] ?: TrackAvailability.AVAILABLE

    private fun trackAt(index: Int): Long = trackId(copies[index] ?: index)

    override suspend fun activeQueue(): List<ActivePlaybackItem> =
        contentTypes.indices.filter { it !in purged && queueItemId(it) !in removedItems }.map { index ->
            ActivePlaybackItem(
                queueItemId = queueItemId(index),
                trackId = trackAt(index),
                uri = "content://track/${trackAt(index)}",
                availability = availabilityOf(trackAt(index)),
            )
        } + added.filter { it.trackId !in purgedTracks && it.queueItemId !in removedItems }

    /** The tracks play in the order they are in. */
    override suspend fun savedQueue(): List<SavedQueueTrack> =
        activeQueue().mapIndexed { position, item ->
            SavedQueueTrack(
                queueItemId = item.queueItemId,
                trackId = item.trackId,
                uri = item.uri,
                availability = item.availability,
                playbackPosition = position,
                durationMs = 3_600_000,
                listeningPointMs = 0,
            )
        }

    private fun contentTypeOf(trackId: Long): ContentType? =
        contentTypes.getOrNull(trackId.toInt() - 1)
            ?: library.getOrNull((trackId - FIRST_LIBRARY_TRACK).toInt())

    override suspend fun trackViewById(trackId: Long): TrackView? =
        contentTypeOf(trackId)?.takeIf { trackId !in purgedTracks }?.let { contentType ->
            TrackView(
                id = trackId,
                uri = "content://track/$trackId",
                title = "Track $trackId",
                artistId = 1,
                artistName = "",
                albumId = 1,
                albumName = "",
                genreId = 1,
                genreName = "",
                contentType = contentType,
                trackNumber = null,
                durationMs = 3_600_000,
                hasEmbeddedArtwork = false,
                availability = TrackAvailability.AVAILABLE,
                fileLastModifiedMs = fileVersions.value[trackId] ?: 1,
            )
        }

    companion object {
        const val FIRST_LIBRARY_TRACK = 201L

        fun queueItemId(index: Int): Long = 100L + index

        fun trackId(index: Int): Long = index + 1L
    }
}
