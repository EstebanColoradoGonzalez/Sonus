package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy

@OptIn(ExperimentalCoroutinesApi::class)
class NowPlayingPublisherTest {
    private val queue = FakeActivePlaybackDao(List(4) { MUSIC })
    private val bus = NowPlayingBus()
    private val shownTrackId: Long?
        get() = bus.state.value.currentTrack?.id

    /** A [Player] that only answers what the publisher asks, from the in-memory engine. */
    private fun enginePlayer(engine: FakeSkipEngine): Player =
        Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, _ ->
            when (method.name) {
                "getPlaybackState" -> {
                    if (engine.isReady) {
                        Player.STATE_READY
                    } else {
                        Player.STATE_IDLE
                    }
                }
                "isPlaying" -> engine.isPlaying && !engine.isAudioTaken
                "getPlayWhenReady" -> engine.isPlaying
                "getRepeatMode" -> engine.repeatMode.toMedia3RepeatMode()
                "getShuffleModeEnabled" -> false
                "isCurrentMediaItemSeekable" -> engine.isSeekable
                else -> error("Unexpected call to ${method.name}")
            }
        } as Player

    private fun TestScope.publisherOf(player: PlayerUnderTest): NowPlayingPublisher {
        // In the background scope: the publisher ticks for as long as a track sounds, and `runTest` would wait forever.
        val scope = backgroundScope + UnconfinedTestDispatcher(testScheduler)
        return NowPlayingPublisher(
            enginePlayer(player.engine),
            player.loadedQueue,
            bus,
            player.coordinators,
            scope,
        )
    }

    @Test
    fun `shows the restored session paused when its file is still being checked`() =
        runTest {
            // Arrange
            val closed = playerUnderTest(queue, index = 1)
            closed.repository.persistCurrentTrack(queueItemId(1), positionMs = 74_000)
            val player = reopenedPlayer(queue, closed.repository)
            val publisher = publisherOf(player)
            bus.awaitRestoration()

            // Act
            player.restores.restore(isWanted = { publisher.isRestorationAwaited })
            publisher.publish()

            // Assert
            assertThat(player.skips.isRestoring).isTrue()
            assertThat(bus.state.value.status).isEqualTo(PlaybackStatus.PAUSED)
            assertThat(bus.state.value.positionMs).isEqualTo(74_000)
            assertThat(bus.state.value.isRestoring).isFalse()
        }

    @Test
    fun `tells that the track is being prepared when the restored session is asked to sound`() =
        runTest {
            // Arrange
            val closed = playerUnderTest(queue, index = 1)
            closed.repository.persistCurrentTrack(queueItemId(1), positionMs = 74_000)
            val player = reopenedPlayer(queue, closed.repository)
            val publisher = publisherOf(player)
            player.restores.restore(isWanted = { true })

            // Act
            player.skips.onPlayRequestChanged(isRequested = true)
            val status = publisher.status

            // Assert
            assertThat(status).isEqualTo(PlaybackStatus.PREPARING)
        }

    @Test
    fun `tells that another app has interrupted the track when it waits for it`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1, positionMs = 74_000)
            val publisher = publisherOf(player)
            publisher.publish()

            // Act
            player.interrupt()
            publisher.publish()
            advanceTimeBy(1_000)
            val waiting = bus.state.value
            player.pause()
            publisher.publish()

            // Assert
            assertThat(waiting.status).isEqualTo(PlaybackStatus.INTERRUPTED)
            assertThat(waiting.positionMs).isEqualTo(74_000)
            assertThat(waiting.isSeekable).isTrue()
            assertThat(bus.state.value.status).isEqualTo(PlaybackStatus.PAUSED)
        }

    @Test
    fun `tells that the track is being prepared when a skip is requested during the wait`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1)
            val publisher = publisherOf(player)
            player.interrupt()

            // Act
            player.skips.skip(NEXT)
            val status = publisher.status

            // Assert
            assertThat(status).isEqualTo(PlaybackStatus.PREPARING)
        }

    @Test
    fun `keeps showing the finished track when the next one is damaged`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0, damaged = setOf(1))
            val publisher = publisherOf(player)
            publisher.publish()

            // Act
            player.finishTrack()
            publisher.publish()
            val shownWhileSkipping = shownTrackId
            advanceTimeBy(PlayerUnderTest.CHECK_MS + 1)
            publisher.publish()

            // Assert
            assertThat(shownWhileSkipping).isEqualTo(trackId(0))
            assertThat(shownTrackId).isEqualTo(trackId(2))
        }

    @Test
    fun `shows the next track at once when it follows without a gap`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            val publisher = publisherOf(player)
            publisher.publish()

            // Act
            player.finishTrack()
            publisher.publish()

            // Assert
            assertThat(shownTrackId).isEqualTo(trackId(1))
        }

    @Test
    fun `goes from the first track to the last one when several skips jump over a damaged one`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0, damaged = setOf(2))
            val publisher = publisherOf(player)
            publisher.publish()

            // Act
            repeat(2) { player.skips.skip(NEXT) }
            val shown =
                List(10) {
                    advanceTimeBy(PlayerUnderTest.CHECK_MS)
                    publisher.publish()
                    shownTrackId
                }

            // Assert
            assertThat(shown.distinct()).containsExactly(trackId(0), trackId(3)).inOrder()
        }

    @Test
    fun `shows the stop when it arrives between two tracks`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0, damaged = setOf(1))
            val publisher = publisherOf(player)
            publisher.publish()
            player.finishTrack()

            // Act
            player.stops.stop()
            publisher.publish()

            // Assert
            assertThat(bus.state.value.status).isEqualTo(PlaybackStatus.STOPPED)
        }

    @Test
    fun `offers to play at once when the pause is not published yet`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            val publisher = publisherOf(player)
            publisher.publish()

            // Act
            player.engine.isPlaying = false
            val published = bus.state.value.status
            val toggle = publisher.controls.toggle

            // Assert
            assertThat(published).isEqualTo(PlaybackStatus.PLAYING)
            assertThat(toggle).isEqualTo(ToggleAction.PLAY)
        }

    @Test
    fun `offers to pause when a skip from the pause is still checking damaged tracks`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0, damaged = setOf(1, 2))
            val publisher = publisherOf(player)
            player.engine.isPlaying = false

            // Act
            player.skips.skip(NEXT)
            val whileChecking =
                List(3) {
                    publisher.controls.toggle.also { advanceTimeBy(PlayerUnderTest.CHECK_MS) }
                }

            // Assert
            assertThat(whileChecking.distinct()).containsExactly(ToggleAction.PAUSE)
        }

    @Test
    fun `stays paused at the start of the track when paused before it is ready`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0, damaged = setOf(1, 2))
            val publisher = publisherOf(player)

            // Act
            player.skips.skip(NEXT)
            player.skips.onPlayRequestChanged(isRequested = false)
            advanceUntilIdle()

            // Assert
            assertThat(player.engine.started).containsExactly(3 to 0L)
            assertThat(player.engine.isPlaying).isFalse()
            assertThat(publisher.controls.toggle).isEqualTo(ToggleAction.PLAY)
        }

    @Test
    fun `offers next over an ended queue only when the whole queue repeats`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 3)
            val publisher = publisherOf(player)
            player.finishTrack()

            // Act
            val offered =
                listOf(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.OFF).map { mode ->
                    player.repeats.changeTo(mode)
                    publisher.controls.skips?.isNextEnabled
                }

            // Assert
            assertThat(offered).containsExactly(false, true, false).inOrder()
        }

    @Test
    fun `does not allow seeking when the queue has ended`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 3)
            val publisher = publisherOf(player)
            val whilePlaying = publisher.controls.canSeek

            // Act
            player.finishTrack()
            val onceEnded = publisher.controls.canSeek

            // Assert
            assertThat(whilePlaying).isTrue()
            assertThat(onceEnded).isFalse()
        }

    @Test
    fun `renews only the current track when a scan finds that its file has changed`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1, positionMs = 74_000)
            val publisher = publisherOf(player)
            publisher.followCurrentTrack()
            val before = mutableListOf<NowPlayingState>()

            // Act
            val renewed =
                listOf(true, false).mapIndexed { round, isPlaying ->
                    player.engine.isPlaying = isPlaying
                    publisher.publish()
                    before += bus.state.value
                    queue.changeFile(trackId(1), fileLastModifiedMs = 50L + round)
                    bus.state.value
                }

            // Assert
            assertThat(renewed.map { it.currentTrack?.fileLastModifiedMs }).containsExactly(50L, 51L).inOrder()
            assertThat(renewed.map { it.status })
                .containsExactly(PlaybackStatus.PLAYING, PlaybackStatus.PAUSED).inOrder()
            assertThat(renewed.map { it.copy(currentTrack = null) })
                .isEqualTo(before.map { it.copy(currentTrack = null) })
        }

    @Test
    fun `changes nothing when the file that changed is of another track`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1)
            val publisher = publisherOf(player)
            publisher.followCurrentTrack()
            publisher.publish()
            val before = bus.state.value

            // Act
            queue.changeFile(trackId(2), fileLastModifiedMs = 50)
            val after = bus.state.value

            // Assert
            assertThat(after).isEqualTo(before)
        }

    @Test
    fun `follows another track when it becomes the current one`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            val publisher = publisherOf(player)
            publisher.followCurrentTrack()
            publisher.publish()
            player.finishTrack()
            publisher.publish()

            // Act
            queue.changeFile(trackId(1), fileLastModifiedMs = 50)
            val shown = bus.state.value.currentTrack

            // Assert
            assertThat(shown?.id).isEqualTo(trackId(1))
            assertThat(shown?.fileLastModifiedMs).isEqualTo(50)
        }

    @Test
    fun `keeps the data of the track until the next publication when it leaves the library`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1)
            val publisher = publisherOf(player)
            publisher.followCurrentTrack()
            publisher.publish()

            // Act
            queue.purgeTrack(trackId(1))
            val onceDeleted = shownTrackId
            publisher.publish()
            val oncePublished = shownTrackId

            // Assert
            assertThat(onceDeleted).isEqualTo(trackId(1))
            assertThat(oncePublished).isNull()
        }
}
