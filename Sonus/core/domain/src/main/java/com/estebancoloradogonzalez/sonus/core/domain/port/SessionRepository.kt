package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import kotlinx.coroutines.flow.Flow

/**
 * Durable session state port (`PlaybackState`/`QueueItem`/`PlaybackProgress`, [RF-14]/[RNF-05]).
 * Keeps the Playback Engine from touching DAOs directly (blueprint §3). Implemented in `:core:data`
 * over Room. What cannot be saved is ignored, so playback goes on (US-030 RN-11), except in [replaceActiveQueue]:
 * without its queue saved there is nothing to play.
 */
@Suppress("TooManyFunctions") // One function per write of the session; the set grows story by story.
interface SessionRepository {
    /**
     * The saved session, read at once, or `null` when its queue is empty or it cannot be read (US-030 RN-11). Reading
     * changes nothing.
     */
    suspend fun savedSession(): SavedSession?

    /** Leaves the session as paused, because it is asked to sound again, wherever it is (US-030 RN-03). */
    suspend fun persistOpened()

    /**
     * Resume marker for a track, or `0` if there is none. Only `PODCAST` tracks ever have one
     * (US-013 Escenario 6, `PlaybackProgress`).
     */
    suspend fun resumePositionMsFor(trackId: TrackId): Long

    /**
     * Saves the listening point of a `PODCAST`, leaving the session untouched (US-024 RN-06). Writes nothing when the
     * track is no longer in the library (US-024 RN-10).
     */
    suspend fun saveListeningPoint(marker: ResumeMarker)

    /** Forgets the listening point of [trackId], if it has one, because it was heard to its end (US-024 RN-05). */
    suspend fun clearListeningPoint(trackId: TrackId)

    /**
     * Replaces the active queue with [entries] in a **single transaction** (Escenario 7): purges the
     * previous `QueueItem` rows and inserts the new ones preserving the double order (`[F-3]`/`[F-8]`),
     * then points `PlaybackState.currentQueueItemId` at the inserted item whose `playbackPosition` is
     * [startPlaybackPosition] (`[F-2]`) and sets `positionMs` to [startPositionMs]. The session
     * is left as paused, since it is about to sound (US-030 RN-03), and without repetition (US-041 RN-10).
     */
    suspend fun replaceActiveQueue(
        entries: List<QueueEntry>,
        startPlaybackPosition: Int,
        startPositionMs: Long,
    )

    /**
     * Persists the exact cut when the Listener pauses (`TRG-PLAY-02`, §5.1, Escenario 5): sets
     * `PlaybackState.resumeStatus = PAUSED` and `positionMs` = [positionMs], leaving the queue pointer
     * and repeat/shuffle untouched. When [podcastTrackId] is non-null (the current track is `PODCAST`)
     * it also upserts that track's `PlaybackProgress` marker to [positionMs]. Both writes happen in a
     * single transaction so the resumable state is always consistent ([RNF-05]).
     */
    suspend fun persistPause(
        positionMs: Long,
        podcastTrackId: TrackId?,
    )

    /**
     * Points the session at the queue position that just became current (US-015 RN-07), or at a new
     * position within it (US-016 RN-04): sets `currentQueueItemId` = [queueItemId] and `positionMs` =
     * [positionMs], leaving repeat/shuffle untouched. Only an open session gets here, so it is left as paused (US-030
     * RN-03). [podcastMarker] saves, in the same transaction, the listening point of the `PODCAST` that was left
     * behind, sought or is sounding.
     */
    suspend fun persistCurrentTrack(
        queueItemId: Long,
        positionMs: Long,
        podcastMarker: ResumeMarker? = null,
    )

    /**
     * Leaves the session stopped at [positionMs] of [queueItemId]: where the Listener stopped it (US-017
     * RN-01), or at the start of the last playable track once the queue is exhausted (US-015 RN-08).
     * [podcastMarker] saves, in the same transaction, the listening point of the `PODCAST` that was left.
     */
    suspend fun persistStopped(
        queueItemId: Long,
        positionMs: Long,
        podcastMarker: ResumeMarker? = null,
    )

    /** Saves the Listener's repeat mode (US-018 RN-10), a preference independent from the queue and position. */
    suspend fun persistRepeatMode(repeatMode: RepeatMode)

    /**
     * Saves whether shuffle is on together with the order the queue plays in, in a single transaction (US-019
     * RN-11): [queueItemIds] lists the whole queue in that order. The original order is left untouched, and so are
     * the ids that are no longer in the queue.
     */
    suspend fun persistShuffle(
        isEnabled: Boolean,
        queueItemIds: List<Long>,
    )

    /**
     * Adds [trackId] to the saved queue as [insertion] says, rewriting both orders without gaps in a single
     * transaction (US-020 RN-04). [queueItemIds] is the enlarged queue in its original order, with `null` where an
     * item is not saved, like the new one; the ids that are no longer in the queue are ignored. The current track is
     * left untouched. Returns the id of the new item, or `null`, writing nothing, when the track is no longer in the
     * library, the saved queue is another one or it cannot be saved (US-030 RN-11).
     */
    suspend fun enqueue(
        trackId: TrackId,
        insertion: QueueInsertion,
        queueItemIds: List<Long?>,
    ): Long?

    /**
     * Removes [queueItemId] from the saved queue, rewriting both orders without gaps in a single transaction (US-021
     * RN-03). When it was the current track, [successorId] is the one the session points at from now on, at
     * [successorPositionMs], and [podcastMarker] the listening point of the `PODCAST` that was left; `null` leaves the
     * session untouched. An empty queue points at no track. Writes nothing when the item is no longer in the queue.
     */
    suspend fun removeFromQueue(
        queueItemId: Long,
        successorId: Long?,
        successorPositionMs: Long,
        podcastMarker: ResumeMarker?,
    )

    /**
     * Saves both orders of the queue, without gaps, in a single transaction (US-022 RN-02): [playbackIds] lists all of
     * it as it plays and [originalIds] in its original order. The ids that are no longer in the queue are ignored.
     * Writes nothing when the saved queue is another one. The current track is left untouched.
     */
    suspend fun reorderQueue(
        playbackIds: List<Long>,
        originalIds: List<Long>,
    )

    /** The saved queue in the order it plays, again whenever it or the catalog changes (US-021 Scenario 2). */
    fun observeQueue(): Flow<List<QueueTrackView>>
}
