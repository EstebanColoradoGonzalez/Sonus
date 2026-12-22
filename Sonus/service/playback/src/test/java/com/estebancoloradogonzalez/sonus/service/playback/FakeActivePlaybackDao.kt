package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackItem
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

/** In-memory queue: position `i` holds the track `i + 1` in the queue item `100 + i`. */
class FakeActivePlaybackDao(
    private val contentTypes: List<ContentType>,
    private val unsupported: Set<Int> = emptySet(),
) : ActivePlaybackDao {
    val size: Int = contentTypes.size

    /** Positions whose track was purged from the catalog, so it left the persisted queue. */
    var purged: Set<Int> = emptySet()

    override suspend fun activeQueue(): List<ActivePlaybackItem> =
        contentTypes.indices.filter { it !in purged }.map { index ->
            ActivePlaybackItem(
                queueItemId = queueItemId(index),
                trackId = trackId(index),
                uri = "content://track/${trackId(index)}",
                availability =
                    if (index in unsupported) TrackAvailability.UNSUPPORTED else TrackAvailability.AVAILABLE,
            )
        }

    override suspend fun trackViewById(trackId: Long): TrackView? =
        contentTypes.getOrNull(trackId.toInt() - 1)?.let { contentType ->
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
            )
        }

    companion object {
        fun queueItemId(index: Int): Long = 100L + index

        fun trackId(index: Int): Long = index + 1L
    }
}
