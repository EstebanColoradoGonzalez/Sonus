package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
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

/**
 * The repeat mode over the real coordinators (US-018). Queue positions are zero-based: P1/M1 is 0. Runs the real
 * persistence over in-memory ports.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackRepeatCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val mixedQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC, PODCAST))
    private val podcastQueue = FakeActivePlaybackDao(listOf(PODCAST))

    @Nested
    inner class ChangingTheMode {
        @Test
        fun `saves the mode and leaves playback alone when it changes`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 74_000)
                val playthroughId = player.skips.playthroughId

                // Act
                player.repeats.changeTo(RepeatMode.ALL)
                runCurrent()

                // Assert
                assertThat(player.repository.repeatMode).isEqualTo(RepeatMode.ALL)
                assertThat(player.engine.repeatMode).isEqualTo(RepeatMode.ALL)
                assertThat(player.engine.currentPositionMs).isEqualTo(74_000L)
                assertThat(player.engine.isPlaying).isTrue()
                assertThat(player.skips.playthroughId).isEqualTo(playthroughId)
            }

        @Test
        fun `stays paused when the mode changes during a pause`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 74_000)
                player.engine.isPlaying = false

                // Act
                player.repeats.changeTo(RepeatMode.ONE)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.engine.currentPositionMs).isEqualTo(74_000L)
            }

        @Test
        fun `writes nothing when the mode is already on`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4).repeating(RepeatMode.ALL)
                val writes = player.repository.writeCount

                // Act
                repeat(2) { player.repeats.changeTo(RepeatMode.ALL) }
                runCurrent()

                // Assert
                assertThat(player.repository.writeCount).isEqualTo(writes)
            }

        @Test
        fun `changes nothing when there is no session`() =
            runTest {
                // Arrange
                val player = playerUnderTest(FakeActivePlaybackDao(emptyList()), index = 0)

                // Act
                player.repeats.changeTo(RepeatMode.ONE)
                runCurrent()

                // Assert
                assertThat(player.engine.repeatMode).isEqualTo(RepeatMode.OFF)
                assertThat(player.repository.repeatMode).isNull()
            }

        @Test
        fun `applies the saved mode when the first queue is loaded`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)
                player.engine.itemCount = 0

                // Act
                player.skips.onSessionLoaded(startIndex = 0, savedRepeatMode = RepeatMode.ONE)

                // Assert
                assertThat(player.engine.repeatMode).isEqualTo(RepeatMode.ONE)
            }

        @Test
        fun `turns off and leaves shuffle alone when a new queue is played`() =
            runTest {
                // Arrange (US-041 Scenario 9, RN-11)
                val order = QueueOrder(listOf(2, 0, 1, 4, 3))
                val players =
                    listOf(RepeatMode.ALL, RepeatMode.ONE).map {
                        playerUnderTest(albumQueue, index = 0).repeating(it).shuffled(order)
                    }

                // Act
                players.forEach { it.skips.onSessionLoaded(startIndex = 0, savedRepeatMode = RepeatMode.OFF) }

                // Assert
                assertThat(players.map { it.engine.repeatMode }.distinct()).containsExactly(RepeatMode.OFF)
                assertThat(players.map { it.engine.shuffledOrder }.distinct()).containsExactly(order)
            }

        @Test
        fun `keeps the mode when the same session goes on`() =
            runTest {
                // Arrange (US-041 Scenario 11)
                val player = playerUnderTest(albumQueue, index = 1)
                player.repeats.changeTo(RepeatMode.ALL)
                val modes = mutableListOf<RepeatMode?>()

                // Act
                listOf(
                    { player.pause() },
                    { player.resume() },
                    { player.skips.skip(NEXT) },
                    { player.skips.skip(PREVIOUS) },
                    { player.finishTrack() },
                ).forEach { order ->
                    order()
                    advanceUntilIdle()
                    modes += player.engine.repeatMode
                    modes += player.repository.repeatMode
                }

                // Assert
                assertThat(modes.distinct()).containsExactly(RepeatMode.ALL)
            }
    }

    @Nested
    inner class NaturalEnd {
        @Test
        fun `goes back to the first track when the last one ends and the whole queue repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4).repeating(RepeatMode.ALL)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `keeps the order of the queue when it starts again`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4).repeating(RepeatMode.ALL)

                // Act
                val visited =
                    List(6) {
                        player.finishTrack()
                        player.engine.currentIndex
                    }

                // Assert
                assertThat(visited).containsExactly(0, 1, 2, 3, 4, 0).inOrder()
            }

        @Test
        fun `repeats the same track every time when one track repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2).repeating(RepeatMode.ONE)

                // Act
                repeat(3) { player.finishTrack() }
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
            }

        @Test
        fun `is a new playthrough saved at its start when a track repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0).repeating(RepeatMode.ONE)
                player.seeks.seek(215_000)
                val playthroughId = player.skips.playthroughId

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.playthroughId).isNotEqualTo(playthroughId)
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `drops a seek when it was meant for the playthrough before the repetition`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0).repeating(RepeatMode.ONE)
                val playthroughId = player.skips.playthroughId
                player.finishTrack()

                // Act
                player.seeks.seek(60_000, playthroughId)

                // Assert
                assertThat(player.engine.sought).isEmpty()
            }

        @Test
        fun `applies the mode that is on when the track ends`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                player.repeats.changeTo(RepeatMode.ALL)
                player.repeats.changeTo(RepeatMode.ONE)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(4)
            }
    }

    @Nested
    inner class Skipping {
        @Test
        fun `crosses the edges when the whole queue repeats`() =
            runTest {
                // Arrange
                val atLast = playerUnderTest(albumQueue, index = 4, positionMs = 60_000).repeating(RepeatMode.ALL)
                val atFirst = playerUnderTest(albumQueue, index = 0, positionMs = 2_000).repeating(RepeatMode.ALL)

                // Act
                atLast.skips.skip(NEXT)
                atFirst.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                atLast.assertSoundsFromStart(0)
                atFirst.assertSoundsFromStart(4)
            }

        @Test
        fun `only the final track sounds when a burst crosses an edge`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3, positionMs = 60_000).repeating(RepeatMode.ALL)

                // Act
                repeat(3) {
                    player.skips.skip(NEXT)
                    advanceTimeBy(TAP_INTERVAL_MS)
                }
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(1 to 0L)
            }

        @Test
        fun `repeats the track it reached when one track repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1, positionMs = 60_000).repeating(RepeatMode.ONE)
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
            }

        @Test
        fun `ends the queue when next is requested on the last track and one track repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4, positionMs = 60_000).repeating(RepeatMode.ONE)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `restarts the only playable track when the whole queue repeats`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(
                        albumQueue,
                        index = 2,
                        positionMs = 60_000,
                        damaged = setOf(0, 1, 3, 4),
                    ).repeating(RepeatMode.ALL)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
            }

        @Test
        fun `uses the mode on at the end of the burst when it changes meanwhile`() =
            runTest {
                // Arrange
                val toAll = playerUnderTest(albumQueue, index = 4, positionMs = 60_000)
                val toOne = playerUnderTest(albumQueue, index = 4, positionMs = 60_000).repeating(RepeatMode.ALL)
                toAll.skips.skip(NEXT)
                toOne.skips.skip(NEXT)
                advanceTimeBy(TAP_INTERVAL_MS)

                // Act
                toAll.repeats.changeTo(RepeatMode.ALL)
                toOne.repeats.changeTo(RepeatMode.ONE)
                advanceUntilIdle()

                // Assert
                toAll.assertSoundsFromStart(0)
                toOne.assertStoppedAt(4)
            }
    }

    @Nested
    inner class Failures {
        @Test
        fun `goes on through the other end when the next track is damaged`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3, damaged = setOf(4)).repeating(RepeatMode.ALL)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `repeats the only playable track when it ends and the whole queue repeats`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(albumQueue, index = 2, damaged = setOf(0, 1, 3, 4)).repeating(RepeatMode.ALL)
                val playthroughId = player.skips.playthroughId

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
                assertThat(player.skips.playthroughId).isNotEqualTo(playthroughId)
            }

        @Test
        fun `ends at the last track that sounded when nothing can be played`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(albumQueue, index = 2, damaged = setOf(0, 1, 3, 4)).repeating(RepeatMode.ALL)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(2)
                assertThat(player.engine.cued).containsExactly(3, 4, 0, 1).inOrder()
                assertThat(player.engine.repeatMode).isEqualTo(RepeatMode.ALL)
            }

        @Test
        fun `ends after one lap when every track starts to sound and then fails`() =
            runTest {
                // Arrange
                val pair = FakeActivePlaybackDao(List(2) { MUSIC })
                val player = playerUnderTest(pair, index = 0).repeating(RepeatMode.ALL)

                // Act
                repeat(2) {
                    player.failTrack()
                    advanceUntilIdle()
                }

                // Assert
                player.assertStoppedAt(1)
                assertThat(player.engine.cued).containsExactly(1)
            }

        @Test
        fun `ends when the only track of the queue fails`() =
            runTest {
                // Arrange
                val single = FakeActivePlaybackDao(listOf(MUSIC))
                val player = playerUnderTest(single, index = 0).repeating(RepeatMode.ALL)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(0)
                assertThat(player.engine.cued).isEmpty()
            }

        @Test
        fun `tries the unmarked failed tracks again when one played to its end in between`() =
            runTest {
                // Arrange
                val trio = FakeActivePlaybackDao(List(3) { MUSIC })
                val player = playerUnderTest(trio, index = 0).repeating(RepeatMode.ALL)
                // A failure of unknown cause leaves the track unmarked (US-029 RN-05).
                player.availability.doubtful = setOf(trackId(0), trackId(1))
                repeat(2) {
                    player.failTrack()
                    advanceUntilIdle()
                }

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `repeats the following track when the one that repeats fails`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2).repeating(RepeatMode.ONE)
                player.failTrack()
                advanceUntilIdle()

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(3)
            }

        @Test
        fun `ends the queue when the last track fails and one track repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4).repeating(RepeatMode.ONE)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `keeps going back when previous finds a damaged track and one track repeats`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(
                        albumQueue,
                        index = 2,
                        positionMs = 2_000,
                        damaged = setOf(1),
                    ).repeating(RepeatMode.ONE)

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }
    }

    @Nested
    inner class SeekingToTheEnd {
        private fun TestScope.atLast(
            mode: RepeatMode,
            isPlaying: Boolean,
        ): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index = 4, positionMs = 60_000).repeating(mode)
            player.engine.isPlaying = isPlaying
            return player
        }

        private fun TestScope.seekToTheEnd(player: PlayerUnderTest) {
            player.seeks.seek(player.engine.durationMs)
            advanceUntilIdle()
        }

        @Test
        fun `goes back to the first track when playing and the whole queue repeats`() =
            runTest {
                // Arrange
                val player = atLast(RepeatMode.ALL, isPlaying = true)

                // Act
                seekToTheEnd(player)

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `starts the track again when playing and one track repeats`() =
            runTest {
                // Arrange
                val player = atLast(RepeatMode.ONE, isPlaying = true)

                // Act
                seekToTheEnd(player)

                // Assert
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `waits at the end when paused`() =
            runTest {
                // Arrange
                val players = listOf(RepeatMode.ALL, RepeatMode.ONE).map { atLast(it, isPlaying = false) }

                // Act
                players.forEach { seekToTheEnd(it) }

                // Assert
                assertThat(players.map { it.seeks.isHeldAtEnd }).containsExactly(true, true)
                assertThat(players.map { it.engine.isPlaying }).containsExactly(false, false)
            }

        @Test
        fun `applies the natural end when it is resumed from there`() =
            runTest {
                // Arrange
                val all = atLast(RepeatMode.ALL, isPlaying = false)
                val one = atLast(RepeatMode.ONE, isPlaying = false)
                seekToTheEnd(all)
                seekToTheEnd(one)

                // Act
                all.resume()
                one.resume()
                advanceUntilIdle()

                // Assert
                all.assertSoundsFromStart(0)
                one.assertSoundsFromStart(4)
            }
    }

    @Nested
    inner class EndedQueue {
        private fun TestScope.endedAtLast(): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index = 4)
            player.finishTrack()
            advanceUntilIdle()
            return player
        }

        @Test
        fun `stays ended when the mode changes`() =
            runTest {
                // Arrange
                val player = endedAtLast()

                // Act
                player.repeats.changeTo(RepeatMode.ALL)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.isPlaying).isFalse()
            }

        @Test
        fun `plays the first track when next is requested and the whole queue repeats`() =
            runTest {
                // Arrange
                val player = endedAtLast()
                player.repeats.changeTo(RepeatMode.ALL)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `plays the last track when previous is requested and the whole queue repeats`() =
            runTest {
                // Arrange
                val player = endedAtLast()
                player.repeats.changeTo(RepeatMode.ALL)

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `ignores next when one track repeats`() =
            runTest {
                // Arrange
                val player = endedAtLast()
                player.repeats.changeTo(RepeatMode.ONE)

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.started).isEmpty()
            }
    }

    @Nested
    inner class StoppedSession {
        private fun TestScope.stoppedAtLast(
            mode: RepeatMode,
            positionMs: Long = 60_000,
            damaged: Set<Int> = emptySet(),
        ): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index = 4, positionMs = positionMs, damaged = damaged)
            player.stops.stop()
            player.repeats.changeTo(mode)
            advanceUntilIdle()
            return player
        }

        @Test
        fun `stays stopped when the mode changes`() =
            runTest {
                // Arrange
                val player = stoppedAtLast(RepeatMode.OFF)

                // Act
                player.repeats.changeTo(RepeatMode.ALL)
                advanceUntilIdle()

                // Assert
                player.assertSessionStoppedAt(index = 4, positionMs = 60_000)
            }

        @Test
        fun `continues from the saved position when it is resumed`() =
            runTest {
                // Arrange
                val player = stoppedAtLast(RepeatMode.ALL)

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(4 to 60_000L)
            }

        @Test
        fun `follows the mode when next is requested`() =
            runTest {
                // Arrange
                val all = stoppedAtLast(RepeatMode.ALL)
                val one = stoppedAtLast(RepeatMode.ONE)

                // Act
                all.skips.skip(NEXT)
                one.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                all.assertSoundsFromStart(0)
                one.assertStoppedAt(4)
            }

        @Test
        fun `goes on at the first track when the stopped one is gone and the whole queue repeats`() =
            runTest {
                // Arrange
                val player = stoppedAtLast(RepeatMode.ALL, damaged = setOf(4))

                // Act
                player.stops.resume()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `applies the natural end when it was stopped at its very end`() =
            runTest {
                // Arrange
                val all = stoppedAtLast(RepeatMode.ALL, positionMs = END_MS)
                val one = stoppedAtLast(RepeatMode.ONE, positionMs = END_MS)

                // Act
                all.stops.resume()
                one.stops.resume()
                advanceUntilIdle()

                // Assert
                all.assertSoundsFromStart(0)
                one.assertSoundsFromStart(4)
            }
    }

    @Nested
    inner class Podcasts {
        private val markers = mapOf(trackId(1) to 2_400_000L, trackId(3) to 750_000L)

        private fun TestScope.repeatedPodcast(): PlayerUnderTest {
            val player = playerUnderTest(mixedQueue, index = 1, markers = markers).repeating(RepeatMode.ONE)
            player.finishTrack()
            advanceUntilIdle()
            return player
        }

        @Test
        fun `starts from zero and forgets its listening point when it repeats`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(mixedQueue, index = 1, markers = markers).repeating(RepeatMode.ONE)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(1)
                assertThat(player.repository.markers).isEqualTo(markers - trackId(1))
            }

        @Test
        fun `starts from its listening point when the queue reaches it`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 2, markers = markers).repeating(RepeatMode.ALL)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 750_000L)
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `starts from its listening point when previous reaches it through the edge`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(
                        mixedQueue,
                        index = 0,
                        positionMs = 2_000,
                        markers = markers,
                    ).repeating(RepeatMode.ALL)

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 750_000L)
            }

        @Test
        fun `takes the new point when it is left with next right after repeating`() =
            runTest {
                // Arrange
                val player = repeatedPodcast()
                player.engine.currentPositionMs = 2_000

                // Act
                player.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers[trackId(1)]).isEqualTo(2_000L)
            }

        @Test
        fun `takes the new point when it is stopped right after repeating`() =
            runTest {
                // Arrange
                val player = repeatedPodcast()
                player.engine.currentPositionMs = 2_000

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers[trackId(1)]).isEqualTo(2_000L)
            }

        @Test
        fun `takes the new point when a position is sought after repeating`() =
            runTest {
                // Arrange
                val player = repeatedPodcast()

                // Act
                player.seeks.seek(600_000)
                advanceUntilIdle()

                // Assert
                assertThat(player.repository.markers[trackId(1)]).isEqualTo(600_000L)
            }

        @Test
        fun `protects the listening point when next or previous restart the only track`() =
            runTest {
                // Arrange
                val players =
                    List(2) {
                        playerUnderTest(podcastQueue, index = 0, positionMs = 3_000_000).repeating(RepeatMode.ALL)
                    }

                // Act
                players.zip(listOf(NEXT, PREVIOUS)).forEach { (player, direction) ->
                    player.skips.skip(direction)
                    advanceUntilIdle()
                    player.sound()
                    player.engine.currentPositionMs = 2_000
                    player.stops.stop()
                }
                advanceUntilIdle()

                // Assert
                assertThat(players.map { it.engine.started.single() }).containsExactly(0 to 0L, 0 to 0L)
                assertThat(players.map { it.repository.markers[trackId(0)] })
                    .containsExactly(3_000_000L, 3_000_000L)
            }
    }

    private companion object {
        const val TAP_INTERVAL_MS = 200L

        /** Where the engine holds a track of the fake at its very end. */
        const val END_MS = 3_599_999L
    }
}
