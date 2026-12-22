package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** The real coordinators over an in-memory engine and in-memory ports. */
class PlayerUnderTest(
    val skips: TrackSkipCoordinator,
    val seeks: TrackSeekCoordinator,
    val stops: TrackStopCoordinator,
    val engine: FakeSkipEngine,
    val repository: FakeSessionRepository,
) {
    /** Resumes like the Media3 listener does. */
    fun resume() {
        engine.isPlaying = true
        skips.onPlayRequestChanged(isRequested = true)
        seeks.onPlaybackResumed()
    }

    /** The current track starts to be heard, like the Media3 listener reports it. */
    fun sound() = skips.protection.onSounding(Playthrough(skips.playthroughId, engine.currentIndex))

    /** The Listener stopped the session at [positionMs] of [index] and nothing sounds. */
    fun assertSessionStoppedAt(
        index: Int,
        positionMs: Long,
    ) {
        assertThat(skips.closure.stoppedAt?.index).isEqualTo(index)
        assertThat(skips.closure.stoppedAt?.positionMs).isEqualTo(positionMs)
        assertThat(engine.isPlaying).isFalse()
        assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(index))
        assertThat(repository.positionMs).isEqualTo(positionMs)
        assertThat(repository.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
    }

    /** The queue ended at [index]. */
    fun assertStoppedAt(index: Int) {
        assertThat(skips.closure.isQueueEnded).isTrue()
        assertThat(engine.currentIndex).isEqualTo(index)
        assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(index))
        assertThat(repository.positionMs).isEqualTo(0L)
        assertThat(repository.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
    }

    companion object {
        const val CHECK_MS = 50L
    }
}

/** A session already sounding at [index]; [damaged] tracks fail when prepared, unknown to the catalog. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.playerUnderTest(
    queue: FakeActivePlaybackDao,
    index: Int,
    positionMs: Long = 0,
    damaged: Set<Int> = emptySet(),
    markers: Map<Long, Long> = emptyMap(),
): PlayerUnderTest {
    val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
    val engine = FakeSkipEngine(queue.size)
    val repository = FakeSessionRepository(markers)
    val loadedQueue = LoadedQueue(queue)
    val session = SessionPersistenceCoordinator(loadedQueue, repository)
    val skips = TrackSkipCoordinator(engine, session, scope)
    engine.onCued = { cued ->
        scope.launch {
            delay(PlayerUnderTest.CHECK_MS)
            if (cued in damaged) {
                skips.onTrackFailed(cued)
            } else {
                skips.onTrackReady(cued)
            }
        }
    }
    scope.launch { loadedQueue.onLoaded(loadedQueue.persisted()) }
    skips.onSessionLoaded(index)
    skips.onTrackReady(index)
    engine.currentIndex = index
    engine.currentPositionMs = positionMs
    val seeks = TrackSeekCoordinator(engine, skips, session, scope)
    val stops = TrackStopCoordinator(engine, skips, session, scope)
    return PlayerUnderTest(skips, seeks, stops, engine, repository).apply { sound() }
}
