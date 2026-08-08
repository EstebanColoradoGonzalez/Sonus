package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack

/**
 * Read-only DAO that resolves the tracks of a playback context in its base sequential order
 * (`TRG-PLAY-01`). Projects directly onto the domain [ResolvedTrack] read-model. Returns every track
 * except `MISSING` (Invariant 2) — including `UNSUPPORTED`, so the queue is complete and the engine
 * skips the unplayable ones when reached ([RF-09]). US-013 Slice A resolves the Album context.
 */
@Dao
interface QueueSourceDao {
    @Query(
        "SELECT t.id AS trackId, t.availability AS availability, t.contentType AS contentType " +
            "FROM track t " +
            "WHERE t.albumId = :albumId AND t.availability != 'MISSING' " +
            "ORDER BY t.trackNumber IS NULL, t.trackNumber ASC, t.title COLLATE NOCASE, t.id",
    )
    suspend fun albumTracks(albumId: Long): List<ResolvedTrack>
}
