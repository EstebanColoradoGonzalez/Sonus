package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView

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
    @Query(
        "SELECT qi.id AS queueItemId, qi.trackId AS trackId, t.uri AS uri, t.availability AS availability " +
            "FROM queue_item qi " +
            "JOIN track t ON t.id = qi.trackId " +
            "ORDER BY qi.originalPosition ASC",
    )
    suspend fun activeQueue(): List<ActivePlaybackItem>

    @Query(
        "SELECT t.id AS id, t.uri AS uri, t.title AS title, " +
            "t.artistId AS artistId, ar.name AS artistName, " +
            "t.albumId AS albumId, al.name AS albumName, " +
            "t.genreId AS genreId, g.name AS genreName, " +
            "t.contentType AS contentType, t.trackNumber AS trackNumber, " +
            "t.durationMs AS durationMs, t.hasEmbeddedArtwork AS hasEmbeddedArtwork, " +
            "t.availability AS availability " +
            "FROM track t " +
            "JOIN artist ar ON ar.id = t.artistId " +
            "JOIN album al ON al.id = t.albumId " +
            "JOIN genre g ON g.id = t.genreId " +
            "WHERE t.id = :trackId",
    )
    suspend fun trackViewById(trackId: Long): TrackView?
}
