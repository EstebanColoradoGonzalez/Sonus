package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackAvailabilityRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

/**
 * Marks the tracks that fail and tells the Listener once about the ones that failed in a row (US-029). What plays
 * instead is up to [TrackSkipCoordinator], which never waits for this (RN-01). Confined to the main thread, like the
 * engine.
 */
class TrackFailureCoordinator(
    private val loadedQueue: LoadedQueue,
    private val availability: TrackAvailabilityRepository,
    private val scope: CoroutineScope,
    private val onNotice: (SkipNotice) -> Unit,
) {
    /** The tracks that failed since one last sounded or was left ready, each one once however often it was tried. */
    private val streak = linkedMapOf<Long, Deferred<FailedTrack?>>()

    /** Every track that failed since the queue was loaded. */
    private val failedTracks = mutableSetOf<Long>()

    /** The order was also rejected by the system, which is what the Listener is told instead (RN-08). */
    private var isMuted = false

    /** Another queue replaces the active one: what was pending is not told (RN-07). */
    fun onQueueLoaded() {
        abandon()
        failedTracks.clear()
    }

    /** The track at [index] could not be played; [isDamaged] tells that its file was read but cannot be decoded. */
    fun onFailed(
        index: Int,
        isDamaged: Boolean,
    ) {
        val trackId = loadedQueue.trackIdAt(index) ?: return
        failedTracks += trackId
        streak.getOrPut(trackId) { scope.async { register(trackId, isDamaged) } }
    }

    /** The failed track, or `null` when it already left the library, so there is nothing to mark nor to tell. */
    private suspend fun register(
        trackId: Long,
        isDamaged: Boolean,
    ): FailedTrack? {
        val track = loadedQueue.trackView(trackId) ?: return null
        val cause = availability.registerFailure(trackId, isDamaged)
        return FailedTrack(track.title, isMissing = cause == TrackAvailability.MISSING)
    }

    fun onOrderRejected() {
        isMuted = true
    }

    /** A track sounds or is left ready. */
    fun onTrackPlayable() = finish(isNothingPlayable = false)

    /** The queue ended; [hasPlayed] tells whether any of its tracks could be played since it was loaded. */
    fun onQueueEnded(hasPlayed: Boolean) {
        val isEveryTrackUnplayable =
            loadedQueue.entries.orEmpty().all { it.trackId in failedTracks || loadedQueue.isUnplayable(it.trackId) }
        finish(isNothingPlayable = !hasPlayed && isEveryTrackUnplayable)
    }

    private fun finish(isNothingPlayable: Boolean) {
        val failures = if (isMuted) emptyList() else streak.values.toList()
        abandon()
        if (failures.isNotEmpty()) {
            scope.launch { noticeOf(failures.awaitAll().filterNotNull(), isNothingPlayable)?.let(onNotice) }
        }
    }

    private fun noticeOf(
        failed: List<FailedTrack>,
        isNothingPlayable: Boolean,
    ): SkipNotice? =
        when {
            failed.isEmpty() -> null
            isNothingPlayable -> SkipNotice.NothingPlayable
            failed.size == 1 -> failed.single().let { SkipNotice.OneTrack(it.title, it.isMissing) }
            else -> SkipNotice.SeveralTracks(failed.size)
        }

    /** The session is stopped or closed before the streak ends: it is not told, but the marks stay (RN-07). */
    fun abandon() {
        streak.clear()
        isMuted = false
    }

    private data class FailedTrack(
        val title: String?,
        val isMissing: Boolean,
    )
}
