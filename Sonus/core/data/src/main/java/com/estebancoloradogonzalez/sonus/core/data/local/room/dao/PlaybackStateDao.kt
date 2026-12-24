package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackState
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus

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

    /**
     * Persists the resumable cut when the Listener pauses (`TRG-PLAY-02`, §5.1): sets [resumeStatus]
     * (`PAUSED`) and the exact [positionMs], leaving the queue pointer and repeat/shuffle untouched.
     * The transient `PLAYING`/`PREPARING` states are never persisted ([RNF-05]).
     */
    @Query("UPDATE playback_state SET resumeStatus = :resumeStatus, positionMs = :positionMs WHERE id = 1")
    suspend fun markPaused(
        resumeStatus: ResumeStatus,
        positionMs: Long,
    )

    /**
     * Closes the session at [positionMs] of [queueItemId], when the Listener stops it (US-017 RN-01) or the
     * queue is exhausted (US-015 RN-08): sets [resumeStatus] (`STOPPED`), leaving repeat/shuffle untouched.
     */
    @Query(
        "UPDATE playback_state SET currentQueueItemId = :queueItemId, positionMs = :positionMs, " +
            "resumeStatus = :resumeStatus WHERE id = 1",
    )
    suspend fun markStopped(
        queueItemId: Long,
        positionMs: Long,
        resumeStatus: ResumeStatus,
    )

    /** Saves how the session is taken up again (US-030 RN-03), leaving the rest untouched. */
    @Query("UPDATE playback_state SET resumeStatus = :resumeStatus WHERE id = 1")
    suspend fun updateResumeStatus(resumeStatus: ResumeStatus)

    /** Saves the repeat mode (`TRG-PLAY-07`, US-018 RN-10), leaving the session untouched. */
    @Query("UPDATE playback_state SET repeatMode = :repeatMode WHERE id = 1")
    suspend fun updateRepeatMode(repeatMode: RepeatMode)

    /** Saves whether shuffle is on (`TRG-PLAY-08`, US-019 RN-11), leaving the session untouched. */
    @Query("UPDATE playback_state SET shuffleEnabled = :isEnabled WHERE id = 1")
    suspend fun updateShuffleEnabled(isEnabled: Boolean)
}
