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
    val engine: FakeSkipEngine,
    val repository: FakeSessionRepository,
) {
    /** Resumes like the Media3 listener does. */
    fun resume() {
        engine.isPlaying = true
        skips.onPlaybackResumed()
        seeks.onPlaybackResumed()
    }

    fun assertStoppedAt(index: Int) {
        assertThat(skips.isQueueEnded).isTrue()
        assertThat(engine.currentIndex).isEqualTo(index)
        assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(index))
        assertThat(repository.positionMs).isEqualTo(0L)
        assertThat(repository.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
    }

    companion object {
        const val CHECK_MS = 50L
    }
}

/** A session already playing [index]; [damaged] tracks fail when prepared, unknown to the catalog. */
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
    val session = SessionPersistenceCoordinator(queue, repository)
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
    skips.onSessionLoaded(index)
    skips.onTrackReady(index)
    engine.currentIndex = index
    engine.currentPositionMs = positionMs
    return PlayerUnderTest(skips, TrackSeekCoordinator(engine, skips, session, scope), engine, repository)
}
