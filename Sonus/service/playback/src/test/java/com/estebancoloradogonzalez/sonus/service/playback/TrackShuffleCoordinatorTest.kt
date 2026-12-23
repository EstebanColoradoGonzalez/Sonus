package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection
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

/**
 * Shuffle over the real coordinators (US-019). Queue positions are zero-based: P1/M1 is 0. Runs the real
 * persistence over in-memory ports.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackShuffleCoordinatorTest {
    private val albumQueue = FakeActivePlaybackDao(List(5) { MUSIC })
    private val original = QueueOrder.sequential(albumQueue.size)

    private fun TestScope.skip(
        player: PlayerUnderTest,
        direction: SkipDirection,
    ) {
        player.skips.skip(direction)
        advanceUntilIdle()
    }

    private fun TestScope.finishTrack(player: PlayerUnderTest) {
        player.finishTrack()
        advanceUntilIdle()
    }

    @Nested
    inner class ChangingTheMode {
        @Test
        fun `puts the current track first and leaves playback alone when it is turned on`() =
            runTest {
                // Arrange
                val players = List(2) { playerUnderTest(albumQueue, index = 2, positionMs = 74_000) }
                players.last().engine.isPlaying = false
                val playthroughIds = players.map { it.skips.playthroughId }

                // Act
                players.forEach { it.shuffleInto(ORDER_X) }
                advanceUntilIdle()

                // Assert
                assertThat(players.map { it.engine.order }).containsExactly(ORDER_X, ORDER_X)
                assertThat(players.map { it.engine.currentIndex }).containsExactly(2, 2)
                assertThat(players.map { it.engine.currentPositionMs }).containsExactly(74_000L, 74_000L)
                assertThat(players.map { it.engine.isPlaying }).containsExactly(true, false).inOrder()
                assertThat(players.map { it.skips.playthroughId }).isEqualTo(playthroughIds)
            }

        @Test
        fun `generates a new complete order when it is turned on each time`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2)

                // Act
                val orders =
                    List(20) {
                        player.shuffles.changeTo(isEnabled = true)
                        val order = player.engine.order.positions
                        player.shuffles.changeTo(isEnabled = false)
                        order
                    }

                // Assert
                assertThat(orders.map { it.first() }.toSet()).containsExactly(2)
                assertThat(orders.map { it.sorted() }.toSet()).containsExactly(original.positions)
                assertThat(orders.toSet().size).isGreaterThan(1)
            }

        @Test
        fun `goes on from the current track in the original order when it is turned off`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3, positionMs = 60_000).shuffled(ORDER_X)

                // Act
                player.shuffles.changeTo(isEnabled = false)
                val positionMs = player.engine.currentPositionMs
                skip(player, NEXT)

                // Assert
                assertThat(positionMs).isEqualTo(60_000L)
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `recovers the original order when it was changed many times`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, positionMs = 60_000).shuffled(ORDER_X)

                // Act
                repeat(11) { player.shuffles.changeTo(isEnabled = it % 2 == 1) }
                skip(player, NEXT)

                // Assert
                assertThat(player.engine.order).isEqualTo(original)
                player.assertSoundsFromStart(1)
            }

        @Test
        fun `ends the queue when it is turned off on the last original track and next is requested`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4, positionMs = 60_000).shuffled(ORDER_X)
                player.shuffles.changeTo(isEnabled = false)

                // Act
                skip(player, NEXT)

                // Assert
                player.assertStoppedAt(4)
            }

        @Test
        fun `saves the mode with its order when it changes`() =
            runTest {
                // Arrange
                val on = playerUnderTest(albumQueue, index = 2)
                val off = playerUnderTest(albumQueue, index = 2).shuffled(ORDER_X)

                // Act
                on.shuffleInto(ORDER_X)
                off.shuffles.changeTo(isEnabled = false)
                runCurrent()

                // Assert
                assertThat(on.repository.isShuffled).isTrue()
                assertThat(on.repository.playbackOrder).isEqualTo(ORDER_X.positions.map(::queueItemId))
                assertThat(off.repository.isShuffled).isFalse()
                assertThat(off.repository.playbackOrder).isEqualTo(original.positions.map(::queueItemId))
            }

        @Test
        fun `keeps the order and writes nothing when it is already on`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 3).shuffled(ORDER_X)
                val writes = player.repository.writeCount

                // Act
                repeat(2) { player.shuffles.changeTo(isEnabled = true) }
                runCurrent()

                // Assert
                assertThat(player.engine.order).isEqualTo(ORDER_X)
                assertThat(player.repository.writeCount).isEqualTo(writes)
            }

        @Test
        fun `changes nothing when there is no session`() =
            runTest {
                // Arrange
                val player = playerUnderTest(FakeActivePlaybackDao(emptyList()), index = 0)

                // Act
                player.shuffles.changeTo(isEnabled = true)
                runCurrent()

                // Assert
                assertThat(player.engine.shuffledOrder).isNull()
                assertThat(player.repository.isShuffled).isNull()
            }

        @Test
        fun `ends in the mode of the last change when it changes rapidly`() =
            runTest {
                // Arrange
                val even = playerUnderTest(albumQueue, index = 2)
                val odd = playerUnderTest(albumQueue, index = 2)

                // Act
                repeat(2) { even.shuffles.changeTo(even.engine.shuffledOrder == null) }
                repeat(5) { odd.shuffles.changeTo(odd.engine.shuffledOrder == null) }
                runCurrent()

                // Assert
                assertThat(even.engine.order).isEqualTo(original)
                assertThat(even.repository.isShuffled).isFalse()
                assertThat(odd.engine.order.positions.first()).isEqualTo(2)
                assertThat(odd.repository.isShuffled).isTrue()
            }

        @Test
        fun `does not affect repetition nor is affected by it when either changes`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2).repeating(RepeatMode.ALL)

                // Act
                player.shuffleInto(ORDER_X)
                val repeatMode = player.engine.repeatMode
                player.repeats.changeTo(RepeatMode.ONE)
                advanceUntilIdle()

                // Assert
                assertThat(repeatMode).isEqualTo(RepeatMode.ALL)
                assertThat(player.engine.order).isEqualTo(ORDER_X)
            }
    }

    @Nested
    inner class LoadingAQueue {
        @Test
        fun `uses the saved mode only when it is the first queue`() =
            runTest {
                // Arrange
                val first = playerUnderTest(albumQueue, index = 0)
                first.engine.itemCount = 0
                val liveOn = playerUnderTest(albumQueue, index = 0).shuffled(ORDER_X)
                val liveOff = playerUnderTest(albumQueue, index = 0)

                // Act
                val modes =
                    listOf(
                        first.shuffles.isEnabledForNewQueue(startShuffled = false, isSavedEnabled = true),
                        first.shuffles.isEnabledForNewQueue(startShuffled = false, isSavedEnabled = false),
                        liveOn.shuffles.isEnabledForNewQueue(startShuffled = false, isSavedEnabled = false),
                        liveOff.shuffles.isEnabledForNewQueue(startShuffled = false, isSavedEnabled = true),
                    )

                // Assert
                assertThat(modes).containsExactly(true, false, true, false).inOrder()
            }

        @Test
        fun `turns on when the content is played shuffled`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0)

                // Act
                val isEnabled = player.shuffles.isEnabledForNewQueue(startShuffled = true, isSavedEnabled = false)

                // Assert
                assertThat(isEnabled).isTrue()
            }

        @Test
        fun `shuffles from the first track and saves it when a queue is loaded shuffled`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2)
                player.random.yieldNext(ORDER_X)

                // Act
                player.shuffles.onQueueLoaded(startIndex = 2, isEnabled = true)
                runCurrent()

                // Assert
                assertThat(player.engine.order).isEqualTo(ORDER_X)
                assertThat(player.repository.isShuffled).isTrue()
                assertThat(player.repository.playbackOrder).isEqualTo(ORDER_X.positions.map(::queueItemId))
            }

        @Test
        fun `keeps the original order when a queue is loaded without shuffle`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2)

                // Act
                player.shuffles.onQueueLoaded(startIndex = 2, isEnabled = false)
                runCurrent()

                // Assert
                assertThat(player.engine.order).isEqualTo(original)
            }

        @Test
        fun `plays the following one of the order when the first track is damaged`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2, damaged = setOf(2, 4)).shuffled(ORDER_X)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(0)
            }
    }

    @Nested
    inner class PlayingTheOrder {
        @Test
        fun `visits every track once and ends when the queue does not repeat`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 2).shuffled(ORDER_X)

                // Act
                val visited =
                    List(4) {
                        finishTrack(player)
                        player.engine.currentIndex
                    }
                finishTrack(player)

                // Assert
                assertThat(visited).containsExactly(4, 0, 3, 1).inOrder()
                player.assertStoppedAt(1)
            }

        @Test
        fun `keeps the same order when the whole queue starts again`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 1).shuffled(ORDER_X).repeating(RepeatMode.ALL)

                // Act
                val visited =
                    List(5) {
                        finishTrack(player)
                        player.engine.currentIndex
                    }

                // Assert
                assertThat(visited).containsExactly(2, 4, 0, 3, 1).inOrder()
            }

        @Test
        fun `repeats the track when it ends and one track repeats`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4).shuffled(ORDER_X).repeating(RepeatMode.ONE)

                // Act
                finishTrack(player)

                // Assert
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `follows the order when skipping`() =
            runTest {
                // Arrange
                val forward = playerUnderTest(albumQueue, index = 4, positionMs = 60_000).shuffled(ORDER_X)
                val back = playerUnderTest(albumQueue, index = 0, positionMs = 2_000).shuffled(ORDER_X)

                // Act
                skip(forward, NEXT)
                skip(back, PREVIOUS)

                // Assert
                forward.assertSoundsFromStart(0)
                back.assertSoundsFromStart(4)
            }
    }

    @Nested
    inner class PurgedTracks {
        private fun TestScope.nextAfterPurging(
            purged: Int,
            turnOff: Boolean,
        ): PlayerUnderTest {
            val queue = FakeActivePlaybackDao(List(5) { MUSIC })
            val player = playerUnderTest(queue, index = 2, positionMs = 60_000).shuffled(ORDER_X)
            queue.purged = setOf(purged)
            if (turnOff) {
                player.shuffles.changeTo(isEnabled = false)
            }
            skip(player, NEXT)
            return player
        }

        @Test
        fun `passes over the purged track when it was the next one of the order`() =
            runTest {
                // Arrange
                val purged = 4

                // Act
                val player = nextAfterPurging(purged, turnOff = false)

                // Assert
                player.assertSoundsFromStart(0)
            }

        @Test
        fun `passes over the purged track when shuffle is turned off`() =
            runTest {
                // Arrange
                val purged = 3

                // Act
                val player = nextAfterPurging(purged, turnOff = true)

                // Assert
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `goes on after the current track when it was the purged one`() =
            runTest {
                // Arrange
                val purged = 2

                // Act
                val player = nextAfterPurging(purged, turnOff = true)

                // Assert
                player.assertSoundsFromStart(3)
            }
    }

    @Nested
    inner class Failures {
        /** P1 ended with the whole queue repeating; P2 and P3 failed and P4 is being prepared. */
        private fun TestScope.failingStreak(damaged: Set<Int>): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index = 0, damaged = damaged).repeating(RepeatMode.ALL)
            player.finishTrack()
            advanceTimeBy(PlayerUnderTest.CHECK_MS + 1)
            return player
        }

        @Test
        fun `does not retry the failed tracks when the order changes during a streak`() =
            runTest {
                // Arrange
                val player = failingStreak(damaged = setOf(1, 2, 3))

                // Act
                player.shuffleInto(QueueOrder(listOf(3, 1, 2, 4, 0)))
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.cued).containsExactly(2, 3, 4).inOrder()
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `ends after trying the rest once when the order changes and everything fails`() =
            runTest {
                // Arrange
                val player = failingStreak(damaged = setOf(0, 1, 2, 3, 4))

                // Act
                player.shuffleInto(QueueOrder(listOf(3, 1, 4, 2, 0)))
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.cued).containsExactly(2, 3, 4, 0).inOrder()
                player.assertStoppedAt(0)
            }

        @Test
        fun `tries a failed track again when another one ended in between`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 0, damaged = setOf(1)).repeating(RepeatMode.ALL)
                finishTrack(player)
                player.shuffleInto(QueueOrder(listOf(2, 1, 4, 3, 0)))

                // Act
                finishTrack(player)

                // Assert
                player.assertSoundsFromStart(4)
            }
    }

    @Nested
    inner class Bursts {
        @Test
        fun `counts every tap over the order on at the end when it changes meanwhile`() =
            runTest {
                // Arrange
                val toOn = playerUnderTest(albumQueue, index = 2, positionMs = 60_000)
                val toOff = playerUnderTest(albumQueue, index = 2, positionMs = 60_000).shuffled(ORDER_X)
                repeat(2) {
                    toOn.skips.skip(NEXT)
                    toOff.skips.skip(NEXT)
                    advanceTimeBy(TAP_INTERVAL_MS)
                }

                // Act
                toOn.shuffleInto(ORDER_X)
                toOff.shuffles.changeTo(isEnabled = false)
                advanceUntilIdle()

                // Assert
                assertThat(toOn.engine.started).containsExactly(0 to 0L)
                assertThat(toOff.engine.started).containsExactly(4 to 0L)
            }
    }

    @Nested
    inner class StoppedSession {
        private fun TestScope.stopped(
            index: Int,
            order: QueueOrder? = null,
        ): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index, positionMs = 60_000)
            player.engine.shuffledOrder = order
            player.stops.stop()
            advanceUntilIdle()
            return player
        }

        @Test
        fun `stays stopped at the same point when the mode changes`() =
            runTest {
                // Arrange
                val player = stopped(index = 2)

                // Act
                player.shuffleInto(ORDER_X)
                advanceTimeBy(WAIT_MS)

                // Assert
                player.assertSessionStoppedAt(index = 2, positionMs = 60_000)
                assertThat(player.engine.order).isEqualTo(ORDER_X)
            }

        @Test
        fun `continues where it was and follows the new order when it is resumed`() =
            runTest {
                // Arrange
                val player = stopped(index = 2)
                player.shuffleInto(ORDER_X)

                // Act
                player.stops.resume()
                advanceUntilIdle()
                finishTrack(player)

                // Assert
                assertThat(player.engine.started).containsExactly(2 to 60_000L)
                player.assertSoundsFromStart(4)
            }

        @Test
        fun `follows the current order when next is requested`() =
            runTest {
                // Arrange
                val turnedOn = stopped(index = 2)
                turnedOn.shuffleInto(ORDER_X)
                val turnedOff = stopped(index = 3, order = ORDER_X)
                turnedOff.shuffles.changeTo(isEnabled = false)
                val unchanged = stopped(index = 3, order = ORDER_X)

                // Act
                val players = listOf(turnedOn, turnedOff, unchanged)
                players.forEach { skip(it, NEXT) }

                // Assert
                assertThat(players.map { it.engine.currentIndex }).containsExactly(4, 4, 1).inOrder()
            }
    }

    @Nested
    inner class EndedQueue {
        private fun TestScope.endedInOriginalOrder(): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index = 4)
            finishTrack(player)
            player.shuffleInto(ORDER_Y)
            advanceUntilIdle()
            return player
        }

        private fun TestScope.endedInRandomOrder(): PlayerUnderTest {
            val player = playerUnderTest(albumQueue, index = 1).shuffled(ORDER_X)
            finishTrack(player)
            player.shuffles.changeTo(isEnabled = false)
            advanceUntilIdle()
            return player
        }

        @Test
        fun `stays ended at the same track when the mode changes`() =
            runTest {
                // Arrange
                val player = playerUnderTest(albumQueue, index = 4)
                finishTrack(player)

                // Act
                player.shuffleInto(ORDER_Y)
                advanceTimeBy(WAIT_MS)

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.isPlaying).isFalse()
            }

        @Test
        fun `restarts the ended track when previous is requested`() =
            runTest {
                // Arrange
                val shuffled = endedInOriginalOrder()
                val sequential = endedInRandomOrder()

                // Act
                skip(shuffled, PREVIOUS)
                skip(sequential, PREVIOUS)

                // Assert
                shuffled.assertSoundsFromStart(4)
                sequential.assertSoundsFromStart(1)
            }

        @Test
        fun `follows the new order when the restarted track ends`() =
            runTest {
                // Arrange
                val shuffled = endedInOriginalOrder()
                val sequential = endedInRandomOrder()
                skip(shuffled, PREVIOUS)
                skip(sequential, PREVIOUS)

                // Act
                finishTrack(shuffled)
                finishTrack(sequential)

                // Assert
                shuffled.assertSoundsFromStart(1)
                sequential.assertSoundsFromStart(2)
            }

        @Test
        fun `ignores next when the whole queue does not repeat`() =
            runTest {
                // Arrange
                val player = endedInOriginalOrder()

                // Act
                skip(player, NEXT)

                // Assert
                player.assertStoppedAt(4)
                assertThat(player.engine.started).isEmpty()
            }

        @Test
        fun `plays the first track of the order when next is requested and the whole queue repeats`() =
            runTest {
                // Arrange
                val shuffled = endedInOriginalOrder().repeating(RepeatMode.ALL)
                val sequential = endedInRandomOrder().repeating(RepeatMode.ALL)

                // Act
                skip(shuffled, NEXT)
                skip(sequential, NEXT)

                // Assert
                shuffled.assertSoundsFromStart(4)
                sequential.assertSoundsFromStart(0)
            }

        @Test
        fun `goes back to the last playable track of the order when the ended one was deleted`() =
            runTest {
                // Arrange
                val lostLast = endedInOriginalOrder()
                val lostTwo = endedInOriginalOrder()
                val lostSecond = endedInRandomOrder()
                lostLast.engine.damaged = setOf(4)
                lostTwo.engine.damaged = setOf(4, 2)
                lostSecond.engine.damaged = setOf(1)

                // Act
                listOf(lostLast, lostTwo, lostSecond).forEach { skip(it, PREVIOUS) }

                // Assert
                lostLast.assertSoundsFromStart(2)
                lostTwo.assertSoundsFromStart(0)
                lostSecond.assertSoundsFromStart(0)
            }
    }

    @Nested
    inner class Podcasts {
        private val mixedQueue = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC, PODCAST))
        private val markers = mapOf(trackId(1) to 2_400_000L, trackId(3) to 750_000L)

        /** M1, M4, M3, M2. */
        private val order = QueueOrder(listOf(0, 3, 2, 1))

        @Test
        fun `starts from its listening point when next reaches it`() =
            runTest {
                // Arrange
                val player =
                    playerUnderTest(mixedQueue, index = 0, positionMs = 60_000, markers = markers).shuffled(order)

                // Act
                skip(player, NEXT)

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 750_000L)
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `starts from its listening point when the queue reaches it`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 0, markers = markers).shuffled(order)

                // Act
                finishTrack(player)

                // Assert
                assertThat(player.engine.started).containsExactly(3 to 750_000L)
                assertThat(player.repository.markers).isEqualTo(markers)
            }

        @Test
        fun `starts from zero when it finished and next leaves the ended queue`() =
            runTest {
                // Arrange
                val player = playerUnderTest(mixedQueue, index = 3, markers = markers)
                finishTrack(player)
                player.shuffles.changeTo(isEnabled = true)
                player.repeats.changeTo(RepeatMode.ALL)

                // Act
                skip(player, NEXT)

                // Assert
                player.assertSoundsFromStart(3)
                assertThat(player.repository.markers).isEqualTo(markers - trackId(3))
            }
    }

    private companion object {
        const val TAP_INTERVAL_MS = 100L
        const val WAIT_MS = 5_000L

        /** P3, P5, P1, P4, P2. */
        val ORDER_X = QueueOrder(listOf(2, 4, 0, 3, 1))

        /** P5, P2, P4, P1, P3. */
        val ORDER_Y = QueueOrder(listOf(4, 1, 3, 0, 2))
    }
}
