package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress

/** DAO for the per-track resume markers (`playback_progress`, blueprint §3 C-03; `[F-11]`). */
@Dao
interface PlaybackProgressDao {
    /** Resume position of a `PODCAST` track, or `null` when there is no marker (US-013 Escenario 6). */
    @Query("SELECT positionMs FROM playback_progress WHERE trackId = :trackId")
    suspend fun positionMsFor(trackId: Long): Long?

    /**
     * Inserts or replaces the resume marker of a `PODCAST` track when it is paused (`TRG-PLAY-02`,
     * Escenario 5). The PK is `trackId`, so `REPLACE` upserts a single operative position per track
     * (a reading bookmark, not a behavioral datum — [RNF-07]).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PlaybackProgress)

    /** Forgets the resume marker of a track, if there is one, because it was heard to its end (US-024 RN-05). */
    @Query("DELETE FROM playback_progress WHERE trackId = :trackId")
    suspend fun delete(trackId: Long)
}
