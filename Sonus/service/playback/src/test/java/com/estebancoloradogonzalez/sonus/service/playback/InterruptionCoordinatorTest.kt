package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** P2, at index 1, sounds at 1:14 unless a test says otherwise. */
@OptIn(ExperimentalCoroutinesApi::class)
class InterruptionCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val podcastQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))

    private fun TestScope.albumAtP2(): PlayerUnderTest = playerUnderTest(albumQueue, index = 1, positionMs = CUT_MS)

    /** Another app silences the track for [durationMs]. Returns whether it sounds afterwards. */
    private fun TestScope.interruptFor(
        player: PlayerUnderTest,
        durationMs: Long,
    ): Boolean {
        player.interrupt()
        advanceTimeBy(durationMs)
        runCurrent()
        player.endInterruption()
        return player.isHeard
    }

    private val PlayerUnderTest.isHeard: Boolean
        get() = engine.isPlaying && !engine.isAudioTaken && !engine.isSilent

    @Nested
    inner class Limit {
        @Test
        fun `goes on from the same point when the interruption lasts two minutes or less`() =
            runTest {
                // Arrange
                val players = List(2) { albumAtP2() }

                // Act
                val sounding = listOf(119_000L, 120_000L).zip(players) { ms, player -> interruptFor(player, ms) }

                // Assert
                assertThat(sounding).containsExactly(true, true)
                assertThat(players.map { it.engine.currentPositionMs }).containsExactly(CUT_MS, CUT_MS)
                assertThat(players.map { it.engine.claimCount }).containsExactly(0, 0)
            }

        @Test
        fun `stays paused when the interruption lasts more than two minutes`() =
            runTest {
                // Arrange
                val player = albumAtP2()

                // Act
                val isSounding = interruptFor(player, 121_000)

                // Assert
                assertThat(isSounding).isFalse()
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.repository.positionMs).isEqualTo(CUT_MS)
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            }

        @Test
        fun `keeps the same limit when another interruption arrives before it sounds again`() =
            runTest {
                // Arrange
                val player = albumAtP2()
                player.interrupt()
                advanceTimeBy(90_000)

                // Act
                player.engine.isAudioTaken = false
                player.interruptions.onAudioReturned()
                player.interruptions.onEngineChanged(isSounding = false)
                val isSounding = interruptFor(player, 60_000)

                // Assert
                assertThat(isSounding).isFalse()
            }

        @Test
        fun `starts a new limit when it sounded between two interruptions`() =
            runTest {
                // Arrange
                val player = albumAtP2()

                // Act
                val sounding =
                    List(2) {
                        val isSounding = interruptFor(player, 90_000)
                        advanceTimeBy(5_000)
                        isSounding
                    }

                // Assert
                assertThat(sounding).containsExactly(true, true)
            }

        @Test
        fun `stays paused when the device was asleep past the limit`() =
            runTest {
                // Arrange
                val player = albumAtP2()
                player.interrupt()

                // Act
                player.engine.asleepMs = 180_000
                player.endInterruption()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
            }
    }

    @Nested
    inner class EndOfTheWait {
        @Test
        fun `does not sound when it was paused, stopped or unplugged during the interruption`() =
            runTest {
                // Arrange
                val endings: List<(PlayerUnderTest) -> Unit> =
                    listOf({ it.pause() }, { it.stops.stop() }, { it.engine.isPlaying = false })
                val players = endings.map { albumAtP2() }

                // Act
                players.zip(endings).forEach { (player, end) ->
                    player.interrupt()
                    end(player)
                    player.interruptions.onEngineChanged(isSounding = false)
                    player.endInterruption()
                }
                advanceUntilIdle()

                // Assert
                assertThat(players.map { it.isHeard }.distinct()).containsExactly(false)
                assertThat(players.map { it.repository.positionMs }.distinct()).containsExactly(CUT_MS)
                assertThat(players.map { it.repository.resumeStatus })
                    .containsExactly(ResumeStatus.PAUSED, ResumeStatus.STOPPED, ResumeStatus.PAUSED)
                    .inOrder()
            }

        @Test
        fun `does not sound when another app takes the audio for good`() =
            runTest {
                // Arrange
                val sounding = albumAtP2()
                val waiting = albumAtP2()
                waiting.interrupt()

                // Act
                listOf(sounding, waiting).forEach {
                    it.loseAudio()
                    it.endInterruption()
                }
                advanceUntilIdle()

                // Assert
                assertThat(listOf(sounding, waiting).map { it.isHeard }).containsExactly(false, false)
                assertThat(sounding.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
                assertThat(sounding.repository.positionMs).isEqualTo(CUT_MS)
                assertThat(sounding.rejectedCount + waiting.rejectedCount).isEqualTo(0)
            }

        @Test
        fun `is not affected by the limit when the Listener asks to play`() =
            runTest {
                // Arrange
                val player = albumAtP2()
                player.interrupt()

                // Act
                player.interruptions.onPlayOrdered()
                player.endInterruption()
                advanceTimeBy(200_000)

                // Assert
                assertThat(player.isHeard).isTrue()
            }
    }

    @Nested
    inner class NothingSounding {
        @Test
        fun `changes nothing when the session is paused, stopped, ended or closed`() =
            runTest {
                // Arrange
                val paused = albumAtP2().apply { pause() }
                val stopped = albumAtP2().apply { stops.stop() }
                val ended = playerUnderTest(albumQueue, index = 4).apply { finishTrack() }
                val closed = playerUnderTest(FakeActivePlaybackDao(emptyList()), 0).apply { engine.isPlaying = false }
                val players = listOf(paused, stopped, ended, closed)
                runCurrent()
                val writes = players.map { it.repository.writeCount }

                // Act
                val sounding = players.map { interruptFor(it, 1_000) }
                advanceUntilIdle()

                // Assert
                assertThat(sounding.distinct()).containsExactly(false)
                assertThat(players.map { it.repository.writeCount }).isEqualTo(writes)
                assertThat(players.map { it.interruptions.isWaiting }.distinct()).containsExactly(false)
            }
    }

    @Nested
    inner class SavedSession {
        @Test
        fun `is paused at the exact point when the track is silenced`() =
            runTest {
                // Arrange
                val player = albumAtP2()

                // Act
                player.interrupt()
                runCurrent()

                // Assert
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
                assertThat(player.repository.positionMs).isEqualTo(CUT_MS)
            }

        @Test
        fun `is not written again when the track goes on by itself`() =
            runTest {
                // Arrange
                val player = albumAtP2()
                player.interrupt()
                runCurrent()
                val writes = player.repository.writeCount

                // Act
                player.endInterruption()
                advanceTimeBy(2_000)

                // Assert
                assertThat(player.repository.writeCount).isEqualTo(writes)
            }

        @Test
        fun `saves the listening point when a podcast is silenced`() =
            runTest {
                // Arrange
                val markers = mapOf(trackId(1) to 2_395_000L)
                val player = playerUnderTest(podcastQueue, index = 1, positionMs = 2_400_000, markers = markers)

                // Act
                player.interrupt()
                runCurrent()

                // Assert
                assertThat(player.repository.markers[trackId(1)]).isEqualTo(2_400_000L)
            }

        @Test
        fun `keeps the previous listening point when the podcast was just restarted`() =
            runTest {
                // Arrange
                val player = playerUnderTest(podcastQueue, index = 1, positionMs = 2_400_000)
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()
                player.sound()
                player.engine.currentPositionMs = 2_000

                // Act
                player.interrupt()
                runCurrent()

                // Assert
                assertThat(player.repository.markers[trackId(1)]).isEqualTo(2_400_000L)
                assertThat(player.repository.positionMs).isEqualTo(2_000L)
            }
    }

    @Nested
    inner class WhilePreparing {
        /** Two quick skips from P2 lead to P4, and another app takes the audio before it sounds. */
        private fun TestScope.interruptedBurst(interrupt: (PlayerUnderTest) -> Unit): PlayerUnderTest {
            val player = albumAtP2()
            repeat(2) { player.skips.skip(NEXT) }
            runCurrent()
            interrupt(player)
            advanceTimeBy(SETTLE_MS)
            return player
        }

        private fun assertSavedAtP4(player: PlayerUnderTest) {
            assertThat(player.engine.currentIndex).isEqualTo(3)
            assertThat(player.repository.currentQueueItemId).isEqualTo(queueItemId(3))
            assertThat(player.repository.positionMs).isEqualTo(0L)
            assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
        }

        @Test
        fun `waits without claiming the audio and sounds when the other app finishes`() =
            runTest {
                // Arrange
                val player = interruptedBurst { it.interrupt() }

                // Act
                val isWaiting = player.interruptions.isWaiting
                val claims = player.engine.claimCount
                player.endInterruption()

                // Assert
                assertThat(isWaiting).isTrue()
                assertThat(claims).isEqualTo(0)
                assertThat(player.isHeard).isTrue()
                assertSavedAtP4(player)
            }

        @Test
        fun `stays paused when the interruption exceeds the limit`() =
            runTest {
                // Arrange
                val player = interruptedBurst { it.interrupt() }

                // Act
                advanceTimeBy(121_000 - SETTLE_MS)
                player.endInterruption()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                assertSavedAtP4(player)
            }

        @Test
        fun `stays paused when the audio is lost for good`() =
            runTest {
                // Arrange
                val player = interruptedBurst { it.loseAudio() }

                // Act
                player.endInterruption()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                assertSavedAtP4(player)
            }
    }

    private companion object {
        const val CUT_MS = 74_000L

        /** More than enough for a burst to settle. */
        const val SETTLE_MS = 1_000L
    }
}
