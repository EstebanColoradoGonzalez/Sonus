package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.UNKNOWN
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** The queue is M1, P, M2 and P was left at 40:00, unless a test says otherwise. */
@OptIn(ExperimentalCoroutinesApi::class)
class ListeningPointCoordinatorTest {
    private val queue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))
    private val markers = mapOf(P to POINT_MS)

    private fun TestScope.podcastAt(
        positionMs: Long,
        saved: Map<Long, Long> = markers,
    ): PlayerUnderTest = playerUnderTest(queue, index = 1, positionMs = positionMs, markers = saved)

    /** P restarted with "previous" and now at [positionMs]. */
    private fun TestScope.restartedAt(positionMs: Long): PlayerUnderTest {
        val player = podcastAt(POINT_MS)
        player.skips.skip(PREVIOUS)
        advanceUntilIdle()
        player.sound()
        player.engine.currentPositionMs = positionMs
        return player
    }

    /** The track sounds for [durationMs] and then stays still. */
    private fun TestScope.soundFor(
        player: PlayerUnderTest,
        durationMs: Long,
    ) {
        player.points.onSoundingChanged(isSounding = true)
        advanceTimeBy(durationMs)
        player.points.onSoundingChanged(isSounding = false)
    }

    @Nested
    inner class Periodically {
        @Test
        fun `saves the session and the same listening point when the podcast sounds for ten seconds`() =
            runTest {
                // Arrange
                val player = podcastAt(2_410_000)

                // Act
                soundFor(player, INTERVAL_MS + 1)

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 2_410_000L)
                assertThat(player.repository.positionMs).isEqualTo(2_410_000L)
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            }

        @Test
        fun `saves the session every ten seconds when a track of any type sounds`() =
            runTest {
                // Arrange
                val others = FakeActivePlaybackDao(listOf(MUSIC, UNKNOWN))
                val players = List(2) { playerUnderTest(others, index = it, positionMs = 60_000) }
                val writes = players.map { it.repository.writeCount }

                // Act
                players.forEach { soundFor(it, 3 * INTERVAL_MS + 5_000) }

                // Assert
                assertThat(players.map { it.repository.positionMs }.distinct()).containsExactly(60_000L)
                assertThat(players.mapIndexed { index, player -> player.repository.writeCount - writes[index] })
                    .containsExactly(3, 3)
            }

        @Test
        fun `saves no session when it is paused or stopped`() =
            runTest {
                // Arrange
                val players = List(2) { playerUnderTest(queue, index = 0, positionMs = 60_000) }
                players.first().pause()
                players.last().stops.stop()
                val writes = players.map { it.repository.writeCount }

                // Act
                players.forEach { it.points.onSoundingChanged(isSounding = false) }
                advanceTimeBy(6 * INTERVAL_MS)

                // Assert
                assertThat(players.map { it.repository.writeCount }).isEqualTo(writes)
            }

        @Test
        fun `saves nothing when the podcast is paused`() =
            runTest {
                // Arrange
                val player = podcastAt(2_410_000)

                // Act
                player.points.onSoundingChanged(isSounding = false)
                advanceTimeBy(3 * INTERVAL_MS)

                // Assert
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `counts from the beginning when it is resumed`() =
            runTest {
                // Arrange
                val player = podcastAt(2_410_000)
                soundFor(player, INTERVAL_MS - 1_000)

                // Act
                soundFor(player, INTERVAL_MS - 1_000)

                // Assert
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `counts from the beginning when another run of the track starts`() =
            runTest {
                // Arrange
                val player = podcastAt(2_410_000)
                player.points.onSoundingChanged(isSounding = true)
                advanceTimeBy(INTERVAL_MS - 1_000)
                player.skips.progress.onStarted(1)

                // Act
                soundFor(player, 2_000)

                // Assert
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `replaces the point before the restart when it sounds for ten seconds`() =
            runTest {
                // Arrange
                val player = restartedAt(10_000)

                // Act
                soundFor(player, INTERVAL_MS + 1)

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 10_000L)
            }

        @Test
        fun `saves nothing when the track is not a podcast`() =
            runTest {
                // Arrange
                val others = FakeActivePlaybackDao(listOf(MUSIC, UNKNOWN))
                val players = List(2) { playerUnderTest(others, index = it, positionMs = 60_000) }

                // Act
                players.forEach { soundFor(it, INTERVAL_MS + 1) }

                // Assert
                assertThat(players.flatMap { it.repository.markers.keys }).isEmpty()
            }

        @Test
        fun `saves nothing when the file does not allow seeking`() =
            runTest {
                // Arrange
                val player = podcastAt(60_000, saved = emptyMap())
                player.engine.isSeekable = false

                // Act
                soundFor(player, INTERVAL_MS + 1)

                // Assert
                assertThat(player.repository.markers).isEmpty()
            }

        @Test
        fun `saves nothing and goes on when the podcast left the library`() =
            runTest {
                // Arrange
                val player = podcastAt(2_410_000, saved = emptyMap())
                queue.purgedTracks = setOf(P)

                // Act
                soundFor(player, INTERVAL_MS + 1)

                // Assert
                assertThat(player.repository.markers).isEmpty()
                assertThat(player.engine.isPlaying).isTrue()
            }

        @Test
        fun `leaves it to the burst when the interval ends during one`() =
            runTest {
                // Arrange
                val player = podcastAt(2_410_000)
                player.points.onSoundingChanged(isSounding = true)
                advanceTimeBy(INTERVAL_MS - 50)
                player.skips.skip(NEXT)

                // Act
                advanceTimeBy(100)
                player.points.onSoundingChanged(isSounding = false)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 2_410_000L)
            }
    }

    @Nested
    inner class Interrupted {
        @Test
        fun `saves where it is when the system silences it`() =
            runTest {
                // Arrange
                val player = podcastAt(2_405_000)

                // Act
                player.points.onInterrupted()

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 2_405_000L)
            }

        @Test
        fun `keeps the point before the restart only when it is within the threshold`() =
            runTest {
                // Arrange
                val within = restartedAt(2_000)
                val past = restartedAt(5_000)

                // Act
                listOf(within, past).forEach { it.points.onInterrupted() }

                // Assert
                assertThat(within.repository.markers).containsExactly(P, POINT_MS)
                assertThat(past.repository.markers).containsExactly(P, 5_000L)
            }

        @Test
        fun `keeps the restart protected when it goes on sounding`() =
            runTest {
                // Arrange
                val player = restartedAt(2_000)
                player.points.onInterrupted()
                player.resume()
                player.engine.currentPositionMs = 3_000

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers).containsExactly(P, POINT_MS)
            }
    }

    @Nested
    inner class BeforeAnotherQueue {
        @Test
        fun `saves where the podcast is when it is playing or paused`() =
            runTest {
                // Arrange
                val players = List(2) { podcastAt(2_405_000) }
                players.last().engine.isPlaying = false

                // Act
                players.forEach { it.points.save() }

                // Assert
                assertThat(players.map { it.repository.markers[P] }).containsExactly(2_405_000L, 2_405_000L)
            }

        @Test
        fun `saves where the first track was left when there are pending taps`() =
            runTest {
                // Arrange
                val player = podcastAt(2_405_000)
                player.skips.skip(NEXT)

                // Act
                player.points.save()

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 2_405_000L)
            }

        @Test
        fun `keeps the saved point when there is no new one`() =
            runTest {
                // Arrange
                val atEnd = podcastAt(3_599_999)
                val restarted = restartedAt(2_000)
                val preparing = podcastAt(0).apply { skips.onSessionLoaded(1, RepeatMode.OFF) }
                val approaching = playerUnderTest(queue, index = 0, positionMs = 60_000, markers = markers)
                approaching.skips.skip(NEXT)
                val players = listOf(atEnd, restarted, preparing, approaching)

                // Act
                players.forEach { it.points.save() }

                // Assert
                assertThat(players.map { it.repository.markers[P] }.distinct()).containsExactly(POINT_MS)
            }

        @Test
        fun `keeps the point saved on stopping when the session is stopped`() =
            runTest {
                // Arrange
                val player = podcastAt(2_405_000)
                player.stops.stop()
                player.engine.currentPositionMs = 0

                // Act
                player.points.save()

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 2_405_000L)
            }

        @Test
        fun `returns after the writes already requested when there is nothing to save`() =
            runTest {
                // Arrange
                val player = podcastAt(2_405_000)
                player.repository.savingMs = 100
                player.points.onInterrupted()
                player.engine.currentPositionMs = 3_599_999

                // Act
                player.points.save()

                // Assert
                assertThat(player.repository.markers).containsExactly(P, 2_405_000L)
            }
    }

    private companion object {
        val P = trackId(1)
        const val POINT_MS = 2_400_000L
        const val INTERVAL_MS = ListeningPointCoordinator.SAVE_INTERVAL_MS
    }
}
