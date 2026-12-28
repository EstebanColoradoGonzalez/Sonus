package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability

/** Room DAO for the `track` table (blueprint §3, C-03). */
@Dao
@Suppress("TooManyFunctions") // The scan, the edits and the availability each need their own queries.
interface TrackDao {
    @Insert
    suspend fun insert(track: Track): Long

    @Update
    suspend fun update(track: Track)

    @Query("SELECT * FROM track WHERE uri = :uri")
    suspend fun findByUri(uri: String): Track?

    @Query("SELECT * FROM track WHERE id = :id")
    suspend fun findById(id: Long): Track?

    @Query("SELECT uri FROM track WHERE id = :id")
    suspend fun findUriById(id: Long): String?

    /** Marks whether the track can be played, leaving everything else as it is (US-029 RN-04). */
    @Query("UPDATE track SET availability = :availability WHERE id = :id")
    suspend fun updateAvailability(
        id: Long,
        availability: TrackAvailability,
    )

    /**
     * Lightweight `uri → fileLastModifiedMs` projection driving the `INCREMENTAL` diff (US-008): the
     * scan compares each discovered file's mtime against these fingerprints to skip unchanged files
     * before re-extracting their metadata (AC1). Projects three columns instead of loading full rows.
     */
    @Query("SELECT uri, fileLastModifiedMs, availability FROM track")
    suspend fun fingerprints(): List<TrackFingerprint>

    @Query("SELECT id, uri, sourceFolderId FROM track")
    suspend fun locations(): List<TrackLocation>

    /** Purges the tracks whose file is gone (Invariant 2). SQLite does not take more than 999 at a time. */
    @Query("DELETE FROM track WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    /** Its places in the playlists and the queue, and its listening point, go with it by cascade (US-038 RN-03). */
    @Query("DELETE FROM track WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM track WHERE availability = :availability")
    suspend fun countByAvailability(availability: TrackAvailability): Int

    /** Tracks discovered under a Source Folder (removal impact, US-006 `TRG-LIB-02`). */
    @Query("SELECT COUNT(*) FROM track WHERE sourceFolderId = :sourceFolderId")
    suspend fun countBySourceFolder(sourceFolderId: Long): Int
}
