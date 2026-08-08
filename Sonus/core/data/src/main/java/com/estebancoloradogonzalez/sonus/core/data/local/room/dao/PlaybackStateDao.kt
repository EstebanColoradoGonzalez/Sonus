package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackState

/** DAO for the `playback_state` singleton (blueprint §3 C-03; `TRG-PLAY-01`). Always row `id = 1`. */
@Dao
interface PlaybackStateDao {
    @Query("SELECT * FROM playback_state WHERE id = 1")
    suspend fun get(): PlaybackState?

    /**
     * Points the singleton at the new current position and playback offset (`[F-2]`). Leaves
     * `repeatMode`/`shuffleEnabled`/`resumeStatus` untouched — no autoplay decision is taken here
     * ([RNF-05]).
     */
    @Query("UPDATE playback_state SET currentQueueItemId = :queueItemId, positionMs = :positionMs WHERE id = 1")
    suspend fun updatePointer(
        queueItemId: Long?,
        positionMs: Long,
    )
}
