package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query

/** DAO for the per-track resume markers (`playback_progress`, blueprint §3 C-03; `[F-11]`). */
@Dao
interface PlaybackProgressDao {
    /** Resume position of a `PODCAST` track, or `null` when there is no marker (US-013 Escenario 6). */
    @Query("SELECT positionMs FROM playback_progress WHERE trackId = :trackId")
    suspend fun positionMsFor(trackId: Long): Long?
}
