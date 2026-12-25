package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** The real coordinators over an in-memory engine and in-memory ports. */
@Suppress("LongParameterList") // Every piece that a test may look at or prepare.
class PlayerUnderTest(
    val coordinators: PlaybackCoordinators,
    val stops: TrackStopCoordinator,
    val engine: FakeSkipEngine,
    val repository: FakeSessionRepository,
    val random: FakeRandom,
    val loadedQueue: LoadedQueue,
    val availability: FakeTrackAvailabilityRepository,
) {
    val skips = coordinators.skips
    val seeks = coordinators.seeks
    val repeats = coordinators.repeats
    val shuffles = coordinators.shuffles
    val enqueues = coordinators.enqueues
    val removals = coordinators.removals
    val reorders = coordinators.reorders
    val points = coordinators.points
    val interruptions = coordinators.interruptions
    val outputLosses = coordinators.outputLosses
    val restores = coordinators.restores

    /** What the Listener was told about the tracks passed over. */
    var notices: List<SkipNotice> = emptyList()

    /** How many orders of the screens were told to be rejected. */
    var rejectedCount = 0

    /** Another app silences the engine for a while, like the Media3 listener reports it. */
    fun interrupt() {
        engine.isAudioTaken = true
        if (engine.isPlaying) {
            interruptions.onInterrupted()
        }
        interruptions.onEngineChanged(isSounding = false)
    }

    /** The other app finishes, and the track goes on if it was still expected to. */
    fun endInterruption() {
        engine.isAudioTaken = false
        interruptions.onAudioReturned()
        interruptions.onEngineChanged(isSounding = engine.isPlaying && !skips.isNavigating)
    }

    /** Another app takes the audio for good. */
    fun loseAudio() {
        engine.isAudioTaken = false
        engine.isPlaying = false
        if (skips.isNavigating) {
            skips.onPlayRequestChanged(isRequested = false)
        } else {
            interruptions.onInterrupted()
        }
        interruptions.onEngineChanged(isSounding = false)
    }

    /** The audio output is lost: the engine pauses by itself and the Media3 listener reports it. */
    fun unplug() {
        val wasPlayRequested = engine.isPlaying
        engine.isPlaying = false
        outputLosses.onOutputLost(wasPlayRequested)
        interruptions.onEngineChanged(isSounding = false)
    }

    /** The Listener pauses, like the player relays it. */
    fun pause() {
        skips.onPlayRequestChanged(isRequested = false)
        engine.pause()
        interruptions.onEngineChanged(isSounding = false)
    }

    /** The same session with [mode] already on. */
    fun repeating(mode: RepeatMode): PlayerUnderTest = apply { engine.repeatMode = mode }

    /** The same session already playing in [order]. */
    fun shuffled(order: QueueOrder): PlayerUnderTest = apply { engine.shuffledOrder = order }

    /** Turns shuffle on, and [order] comes out. */
    fun shuffleInto(order: QueueOrder) {
        random.yieldNext(order)
        shuffles.changeTo(isEnabled = true)
    }

    /** The current track plays to its end and the engine goes on by itself, like Media3 reports it. */
    fun finishTrack() {
        val index = engine.currentIndex
        // The Media3 listener does it after every event.
        skips.updateEnd()
        if (engine.endsWithCurrent) {
            engine.isPlaying = false
            skips.onTrackCompleted(index)
            return
        }
        val following = engine.order.positions.dropWhile { it != index }.drop(1)
        val next =
            when (engine.repeatMode) {
                RepeatMode.OFF -> following.firstOrNull()
                RepeatMode.ONE -> index
                RepeatMode.ALL -> following.firstOrNull() ?: engine.order.positions.first()
            }
        if (next == null) {
            skips.onTrackCompleted(index)
            return
        }
        skips.onTrackPassed()
        engine.currentIndex = next
        engine.currentPositionMs = 0
        if (next in engine.damaged) {
            skips.onTrackFailed(next, isDamaged = true)
        } else {
            skips.onTrackReady(next)
            sound()
        }
    }

    /** The Listener plays another queue as long as this one, from its first track, which is being prepared. */
    fun loadAnotherQueue(damaged: Set<Int>) {
        engine.damaged = damaged
        skips.onSessionLoaded(startIndex = 0, savedRepeatMode = RepeatMode.OFF)
        engine.isPlaying = true
        engine.cue(index = 0)
    }

    /** The current track fails while it is sounding. */
    fun failTrack() = skips.onTrackFailed(engine.currentIndex, isDamaged = true)

    /** The session is at the start of the track at [index], which is sounding. */
    fun assertSoundsFromStart(index: Int) {
        assertThat(engine.currentIndex).isEqualTo(index)
        assertThat(engine.currentPositionMs).isEqualTo(0L)
        assertThat(engine.isPlaying).isTrue()
        assertThat(engine.isSilent).isFalse()
        assertThat(skips.closure.isOpen).isTrue()
        assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(index))
        assertThat(repository.positionMs).isEqualTo(0L)
    }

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
    engine.damaged = damaged
    val player = wiredPlayer(queue, engine, FakeSessionRepository(markers, queue), scope)
    // What other sessions added to the shared queue is not part of this one.
    scope.launch { player.loadedQueue.onLoaded(player.loadedQueue.persisted().take(queue.size)) }
    player.skips.onSessionLoaded(index, savedRepeatMode = RepeatMode.OFF)
    player.skips.onTrackReady(index)
    engine.currentIndex = index
    engine.currentPositionMs = positionMs
    player.follow()
    player.sound()
    return player
}

/** The app was closed and is open again, over what [repository] saved of [queue]. Nothing is loaded yet. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.reopenedPlayer(
    queue: FakeActivePlaybackDao,
    repository: FakeSessionRepository,
    damaged: Set<Int> = emptySet(),
    queueLock: Mutex = Mutex(),
): PlayerUnderTest {
    val engine = FakeSkipEngine(itemCount = 0)
    engine.isPlaying = false
    engine.isReady = false
    engine.damaged = damaged
    val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
    val player = wiredPlayer(queue, engine, repository, scope, queueLock)
    player.follow()
    return player
}

/** Like the service does when it starts. */
private fun PlayerUnderTest.follow() {
    points.followSaved()
    skips.followAvailability()
}

private fun TestScope.wiredPlayer(
    queue: FakeActivePlaybackDao,
    engine: FakeSkipEngine,
    repository: FakeSessionRepository,
    scope: CoroutineScope,
    queueLock: Mutex = Mutex(),
): PlayerUnderTest {
    val loadedQueue = LoadedQueue(queue)
    val session = SessionPersistenceCoordinator(loadedQueue, repository)
    var onOrderRejected = {}
    var onNotice: (SkipNotice) -> Unit = {}
    val availability = FakeTrackAvailabilityRepository(queue)
    val failures = TrackFailureCoordinator(loadedQueue, availability, scope) { onNotice(it) }
    val skips = TrackSkipCoordinator(engine, loadedQueue, session, scope, failures) { onOrderRejected() }
    engine.answerChecksOf(skips, scope)
    val stops = TrackStopCoordinator(engine, skips, session, scope)
    val random = FakeRandom()
    queue.listeningPoints = repository.listeningPoints
    val coordinators = coordinatorsOver(engine, skips, loadedQueue, session, scope, random, queueLock)
    val player = PlayerUnderTest(coordinators, stops, engine, repository, random, loadedQueue, availability)
    onOrderRejected = { player.rejectedCount++ }
    onNotice = { player.notices += it }
    return player
}

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // What every coordinator shares.
private fun TestScope.coordinatorsOver(
    engine: FakeSkipEngine,
    skips: TrackSkipCoordinator,
    loadedQueue: LoadedQueue,
    session: SessionPersistenceCoordinator,
    scope: CoroutineScope,
    random: FakeRandom,
    queueLock: Mutex,
): PlaybackCoordinators {
    val seeks = TrackSeekCoordinator(engine, skips, session, scope)
    val enqueues = TrackEnqueueCoordinator(engine, skips, loadedQueue, session, queueLock)
    val points = ListeningPointCoordinator(skips, loadedQueue, session, scope)
    val interruptions =
        InterruptionCoordinator(engine, skips, session, points, scope) { testScheduler.currentTime + engine.asleepMs }
    return PlaybackCoordinators(
        skips = skips,
        seeks = seeks,
        repeats = TrackRepeatCoordinator(engine, session, scope),
        shuffles = TrackShuffleCoordinator(engine, skips, session, scope, random),
        enqueues = enqueues,
        removals = TrackRemovalCoordinator(engine, skips, seeks, loadedQueue, session, queueLock),
        reorders = TrackReorderCoordinator(engine, skips, seeks, loadedQueue, session, queueLock),
        points = points,
        interruptions = interruptions,
        outputLosses = OutputLossCoordinator(engine, skips, interruptions),
        restores = SessionRestoreCoordinator(engine, skips, seeks, enqueues, loadedQueue, session),
    )
}

/** Tells [skips] whether each cued track can be played, like the Media3 listener does. */
private fun FakeSkipEngine.answerChecksOf(
    skips: TrackSkipCoordinator,
    scope: CoroutineScope,
) {
    onCued = { cued ->
        val cuedItemCount = itemCount
        val cuedMoveCount = moveCount
        scope.launch {
            delay(PlayerUnderTest.CHECK_MS)
            // A track added or moved meanwhile may have changed the position of the one that was cued.
            val isSameQueue = itemCount == cuedItemCount && moveCount == cuedMoveCount
            val current = if (isSameQueue) cued else currentIndex
            if (current in damaged) {
                skips.onTrackFailed(current, isDamaged = true)
            } else {
                skips.onTrackReady(current)
            }
        }
    }
}
