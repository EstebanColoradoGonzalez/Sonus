package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedQueueTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import kotlinx.coroutines.flow.Flow

private const val ACTIVE_QUEUE =
    "SELECT qi.id AS queueItemId, qi.trackId AS trackId, t.uri AS uri, t.availability AS availability " +
        "FROM queue_item qi " +
        "JOIN track t ON t.id = qi.trackId " +
        "ORDER BY qi.originalPosition ASC"

private const val TRACK_VIEW =
    "SELECT t.id AS id, t.uri AS uri, t.title AS title, " +
        "t.artistId AS artistId, ar.name AS artistName, " +
        "t.albumId AS albumId, al.name AS albumName, " +
        "t.genreId AS genreId, g.name AS genreName, " +
        "t.contentType AS contentType, t.trackNumber AS trackNumber, " +
        "t.durationMs AS durationMs, t.hasEmbeddedArtwork AS hasEmbeddedArtwork, " +
        "t.availability AS availability, t.fileLastModifiedMs AS fileLastModifiedMs " +
        "FROM track t " +
        "JOIN artist ar ON ar.id = t.artistId " +
        "JOIN album al ON al.id = t.albumId " +
        "JOIN genre g ON g.id = t.genreId " +
        "WHERE t.id = :trackId"

/**
 * Read-only DAO the Playback Engine uses to hydrate the active session (blueprint §3 C-02→C-03):
 * the persisted queue joined with track data ([activeQueue], in its stable `originalPosition` order, so
 * that changing the order it plays in moves no track within the engine, US-019)
 * and the presentation projection of a single track for the now-playing state ([trackViewById]).
 * `MISSING` filtering is not applied here — the queue is played as persisted and unplayable positions
 * are skipped at runtime ([RF-09]).
 */
@Dao
interface ActivePlaybackDao {
    @Query(ACTIVE_QUEUE)
    suspend fun activeQueue(): List<ActivePlaybackItem>

    /** Same as [activeQueue], again whenever the queue or the catalog changes. */
    @Query(ACTIVE_QUEUE)
    fun observeActiveQueue(): Flow<List<ActivePlaybackItem>>

    /** The queue in its original order with what restoring the session needs (US-030). */
    @Query(
        "SELECT qi.id AS queueItemId, qi.trackId AS trackId, t.uri AS uri, t.availability AS availability, " +
            "qi.playbackPosition AS playbackPosition, t.durationMs AS durationMs, " +
            "COALESCE(p.positionMs, 0) AS listeningPointMs " +
            "FROM queue_item qi " +
            "JOIN track t ON t.id = qi.trackId " +
            "LEFT JOIN playback_progress p ON p.trackId = t.id AND t.contentType = 'PODCAST' " +
            "ORDER BY qi.originalPosition ASC",
    )
    suspend fun savedQueue(): List<SavedQueueTrack>

    /** The queue as the Listener sees it, in the order it plays (US-021), again whenever it or the catalog changes. */
    @Query(
        "SELECT qi.id AS queueItemId, t.title AS title, ar.name AS artistName, t.availability AS availability, " +
            "t.uri AS uri, t.hasEmbeddedArtwork AS hasEmbeddedArtwork, " +
            "t.fileLastModifiedMs AS fileLastModifiedMs " +
            "FROM queue_item qi " +
            "JOIN track t ON t.id = qi.trackId " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "ORDER BY qi.playbackPosition ASC",
    )
    fun observeQueueTracks(): Flow<List<QueueTrackView>>

    /** The listening point of every `PODCAST` that has one (US-024), again whenever any changes. */
    @Query(
        "SELECT p.trackId AS trackId, p.positionMs AS positionMs " +
            "FROM playback_progress p " +
            "JOIN track t ON t.id = p.trackId " +
            "WHERE t.contentType = 'PODCAST'",
    )
    fun observeListeningPoints(): Flow<List<ResumeMarker>>

    @Query(TRACK_VIEW)
    suspend fun trackViewById(trackId: Long): TrackView?

    /** Same as [trackViewById], again whenever the catalog changes; `null` once it leaves it (US-040). */
    @Query(TRACK_VIEW)
    fun observeTrackView(trackId: Long): Flow<TrackView?>
}
