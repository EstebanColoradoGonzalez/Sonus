package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability.AVAILABLE
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability.MISSING
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability.UNSUPPORTED
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** What is marked and told when tracks fail (US-029). Queue positions are zero-based: P1 is 0 and P5 is 4. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackSkipCoordinatorFailureTest {
    private val queue = FakeActivePlaybackDao(List(5) { MUSIC })

    private fun marked(vararg positions: Int) = FakeActivePlaybackDao(List(5) { MUSIC }, positions.toSet())

    private fun onlyOne(position: Int) = SkipNotice.OneTrack("Track ${trackId(position)}", isMissing = false)

    private fun availabilities(from: FakeActivePlaybackDao = queue) = List(5) { from.availabilityOf(trackId(it)) }

    /** The track at [index] ends and the next one that can be played takes over. */
    private fun TestScope.finishAt(
        index: Int,
        damaged: Set<Int>,
        from: FakeActivePlaybackDao = queue,
        prepare: PlayerUnderTest.() -> Unit = {},
    ): PlayerUnderTest =
        playerUnderTest(from, index, damaged = damaged).apply(prepare).also {
            it.finishTrack()
            advanceUntilIdle()
        }

    @Nested
    inner class NaturalAdvance {
        @Test
        fun `marks and tells the damaged track when the following one sounds`() =
            runTest {
                // Arrange
                val damaged = setOf(2)

                // Act
                val player = finishAt(index = 1, damaged)

                // Assert
                player.assertSoundsFromStart(3)
                assertThat(player.notices).containsExactly(onlyOne(2))
                assertThat(availabilities()).isEqualTo(listOf(AVAILABLE, AVAILABLE, UNSUPPORTED, AVAILABLE, AVAILABLE))
            }

        @Test
        fun `marks as missing and tells it when the file is gone`() =
            runTest {
                // Arrange
                val damaged = setOf(2)

                // Act
                val player = finishAt(index = 1, damaged) { availability.missing = setOf(trackId(2)) }

                // Assert
                assertThat(player.notices).containsExactly(SkipNotice.OneTrack("Track 3", isMissing = true))
                assertThat(queue.availabilityOf(trackId(2))).isEqualTo(MISSING)
            }

        @Test
        fun `tells it without marking when the cause is in doubt`() =
            runTest {
                // Arrange
                val damaged = setOf(2)

                // Act
                val player = finishAt(index = 1, damaged) { availability.doubtful = setOf(trackId(2)) }

                // Assert
                player.assertSoundsFromStart(3)
                assertThat(player.notices).containsExactly(onlyOne(2))
                assertThat(queue.availabilityOf(trackId(2))).isEqualTo(AVAILABLE)
            }

        @Test
        fun `goes on with the following track when one fails halfway`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = 74_000)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
                assertThat(player.notices).containsExactly(onlyOne(1))
                assertThat(queue.availabilityOf(trackId(1))).isEqualTo(UNSUPPORTED)
            }

        @Test
        fun `keeps the listening point when a podcast fails halfway`() =
            runTest {
                // Arrange
                val mixed = FakeActivePlaybackDao(listOf(MUSIC, PODCAST, MUSIC))
                val player =
                    playerUnderTest(mixed, index = 1, positionMs = 1_500_000, markers = mapOf(trackId(1) to 1_490_000))

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
                assertThat(player.repository.markers).containsExactly(trackId(1), 1_490_000L)
            }

        @Test
        fun `starts the following track without waiting when finding out the cause takes long`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, damaged = setOf(2))
                player.availability.checkMs = 5_000

                // Act
                player.finishTrack()
                testScheduler.advanceTimeBy(1_000)
                val indexInTime = player.engine.currentIndex
                val noticesInTime = player.notices
                advanceUntilIdle()

                // Assert
                assertThat(indexInTime).isEqualTo(3)
                assertThat(noticesInTime).isEmpty()
                assertThat(player.notices).containsExactly(onlyOne(2))
            }

        @Test
        fun `plays and tells the same when the mark cannot be saved`() =
            runTest {
                // Arrange
                val damaged = setOf(2)

                // Act
                val player = finishAt(index = 1, damaged) { availability.canSave = false }

                // Assert
                player.assertSoundsFromStart(3)
                assertThat(player.notices).containsExactly(onlyOne(2))
                assertThat(queue.availabilityOf(trackId(2))).isEqualTo(AVAILABLE)
            }

        @Test
        fun `goes on from the beginning when the queue repeats and its first track fails`() =
            runTest {
                // Arrange
                val damaged = setOf(0)

                // Act
                val player = finishAt(index = 4, damaged) { repeating(RepeatMode.ALL) }

                // Assert
                player.assertSoundsFromStart(1)
                assertThat(player.notices).containsExactly(onlyOne(0))
            }

        @Test
        fun `repeats the following track when the one that repeats fails`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1).repeating(RepeatMode.ONE)

                // Act
                player.failTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
                assertThat(player.engine.repeatMode).isEqualTo(RepeatMode.ONE)
            }

        @Test
        fun `follows the shuffled order when the next one in it fails`() =
            runTest {
                // Arrange
                val order = QueueOrder(listOf(1, 4, 0, 2, 3))

                // Act
                val player = finishAt(index = 1, damaged = setOf(4)) { shuffled(order) }

                // Assert
                player.assertSoundsFromStart(0)
                assertThat(player.notices).containsExactly(onlyOne(4))
            }
    }

    @Nested
    inner class SeveralInARow {
        @Test
        fun `tells them once when the following one sounds`() =
            runTest {
                // Arrange
                val damaged = setOf(1, 2, 3)

                // Act
                val player = finishAt(index = 0, damaged) { availability.missing = setOf(trackId(2)) }

                // Assert
                player.assertSoundsFromStart(4)
                assertThat(player.notices).containsExactly(SkipNotice.SeveralTracks(3))
                assertThat(currentTime).isAtMost(3 * 1_000L)
            }

        @Test
        fun `does not count the ones already marked when others fail`() =
            runTest {
                // Arrange
                val damaged = setOf(1, 2, 3)

                // Act
                val two = finishAt(index = 0, damaged, marked(2))
                val one = finishAt(index = 0, setOf(1, 2), marked(2))

                // Assert
                assertThat(two.engine.currentIndex).isEqualTo(4)
                assertThat(two.notices).containsExactly(SkipNotice.SeveralTracks(2))
                assertThat(one.engine.currentIndex).isEqualTo(3)
                assertThat(one.notices).containsExactly(onlyOne(1))
            }

        @Test
        fun `counts a track once when it is in two places of the queue`() =
            runTest {
                // Arrange
                queue.copies = mapOf(2 to 1)

                // Act
                val player =
                    finishAt(index = 0, damaged = setOf(1, 2)) { availability.doubtful = setOf(trackId(1)) }

                // Assert
                player.assertSoundsFromStart(3)
                assertThat(player.notices).containsExactly(onlyOne(1))
            }

        @Test
        fun `tells each one when a track sounded in between`() =
            runTest {
                // Arrange
                val player = finishAt(index = 0, damaged = setOf(1, 3))

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                assertThat(player.notices).containsExactly(onlyOne(1), onlyOne(3)).inOrder()
            }
    }

    @Nested
    inner class QueueEnd {
        private fun TestScope.loaded(
            damaged: Set<Int>,
            from: FakeActivePlaybackDao = queue,
        ): PlayerUnderTest =
            playerUnderTest(from, index = 0).also {
                it.loadAnotherQueue(damaged)
                advanceUntilIdle()
            }

        @Test
        fun `tells that nothing can be played when every track fails`() =
            runTest {
                // Arrange
                val single = FakeActivePlaybackDao(listOf(MUSIC))

                // Act
                val players = listOf(loaded(setOf(0, 1, 2, 3, 4)), loaded(setOf(0), single))

                // Assert
                assertThat(players.map { it.skips.closure.isQueueEnded }).containsExactly(true, true)
                assertThat(players.map { it.notices })
                    .containsExactly(listOf(SkipNotice.NothingPlayable), listOf(SkipNotice.NothingPlayable))
            }

        @Test
        fun `tells that nothing can be played when the ones that did not fail were already marked`() =
            runTest {
                // Arrange
                val withMarked = marked(3)

                // Act
                val player = loaded(setOf(0, 1, 2, 4), withMarked)

                // Assert
                assertThat(player.engine.cued).doesNotContain(3)
                assertThat(player.notices).containsExactly(SkipNotice.NothingPlayable)
            }

        @Test
        fun `tells how many failed when the previous ones were not tried`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0)
                player.engine.damaged = setOf(3, 4)
                player.skips.onSessionLoaded(startIndex = 3, savedRepeatMode = RepeatMode.OFF)

                // Act
                player.engine.cue(index = 3)
                advanceUntilIdle()

                // Assert
                assertThat(player.skips.closure.isQueueEnded).isTrue()
                assertThat(player.notices).containsExactly(SkipNotice.SeveralTracks(2))
            }

        @Test
        fun `ends at the last track that sounded when the remaining ones fail`() =
            runTest {
                // Arrange
                val last = FakeActivePlaybackDao(List(5) { MUSIC })

                // Act
                val one = finishAt(index = 3, damaged = setOf(4), last)
                val two = finishAt(index = 2, damaged = setOf(3, 4))

                // Assert
                one.assertStoppedAt(3)
                assertThat(one.notices).containsExactly(onlyOne(4))
                two.assertStoppedAt(2)
                assertThat(two.notices).containsExactly(SkipNotice.SeveralTracks(2))
            }
    }

    @Nested
    inner class Skipping {
        @Test
        fun `marks and tells the ones passed over when a skip is requested`() =
            runTest {
                // Arrange
                val next = playerUnderTest(FakeActivePlaybackDao(List(5) { MUSIC }), index = 1, damaged = setOf(2))
                val previous = playerUnderTest(FakeActivePlaybackDao(List(5) { MUSIC }), index = 3, damaged = setOf(2))
                val several = playerUnderTest(queue, index = 0, damaged = setOf(1, 2))

                // Act
                next.skips.skip(NEXT)
                previous.skips.skip(PREVIOUS)
                several.skips.skip(NEXT)
                advanceUntilIdle()

                // Assert
                assertThat(listOf(next, previous, several).map { it.engine.currentIndex })
                    .containsExactly(3, 1, 3).inOrder()
                assertThat(next.notices).containsExactly(onlyOne(2))
                assertThat(previous.notices).containsExactly(onlyOne(2))
                assertThat(several.notices).containsExactly(SkipNotice.SeveralTracks(2))
            }

        @Test
        fun `restarts the current track and tells it when the only previous one fails`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, positionMs = 2_000, damaged = setOf(0))

                // Act
                player.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(1)
                assertThat(player.notices).containsExactly(onlyOne(0))
            }

        @Test
        fun `tells it once when several taps pass over the same track`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, damaged = setOf(1))

                // Act
                repeat(2) { player.skips.skip(NEXT) }
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(3)
                assertThat(player.notices).containsExactly(onlyOne(1))
            }
    }

    @Nested
    inner class AlreadyMarked {
        @Test
        fun `does not try nor tell the marked track when its turn comes`() =
            runTest {
                // Arrange
                val ended = finishAt(index = 1, damaged = setOf(2), marked(2))
                val next = playerUnderTest(marked(2), index = 1, damaged = setOf(2))
                val previous = playerUnderTest(marked(2), index = 3, damaged = setOf(2))

                // Act
                next.skips.skip(NEXT)
                previous.skips.skip(PREVIOUS)
                advanceUntilIdle()

                // Assert
                val players = listOf(ended, next, previous)
                assertThat(players.map { it.engine.currentIndex }).containsExactly(3, 3, 1).inOrder()
                assertThat(players.flatMap { it.engine.cued }).doesNotContain(2)
                assertThat(players.flatMap { it.notices }).isEmpty()
            }

        @Test
        fun `ends the queue without telling it when only marked tracks are left`() =
            runTest {
                // Arrange
                val withMarked = marked(2, 3, 4)

                // Act
                val player = finishAt(index = 1, damaged = emptySet(), withMarked)

                // Assert
                player.assertStoppedAt(1)
                assertThat(player.engine.cued).isEmpty()
                assertThat(player.notices).isEmpty()
            }

        @Test
        fun `does not try its other place when a track was marked by failing`() =
            runTest {
                // Arrange
                queue.copies = mapOf(3 to 1)
                val player = finishAt(index = 0, damaged = setOf(1, 3))

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(4)
                assertThat(player.engine.cued).doesNotContain(3)
                assertThat(player.notices).containsExactly(onlyOne(1))
            }

        @Test
        fun `plays the track again when a scan recovers it`() =
            runTest {
                // Arrange
                val recovered = marked(2)
                val player = playerUnderTest(recovered, index = 1)
                recovered.mark(trackId(2), AVAILABLE)

                // Act
                player.finishTrack()
                advanceUntilIdle()

                // Assert
                player.assertSoundsFromStart(2)
            }

        @Test
        fun `lets the engine go on without a gap when what follows is not marked`() =
            runTest {
                // Arrange
                val player = playerUnderTest(marked(3), index = 1)

                // Act
                player.skips.updateEnd()
                val beforePlayable = player.engine.endsWithCurrent
                player.engine.currentIndex = 2
                player.skips.updateEnd()
                val beforeMarked = player.engine.endsWithCurrent

                // Assert
                assertThat(beforePlayable).isFalse()
                assertThat(beforeMarked).isTrue()
            }
    }

    @Nested
    inner class NothingSounding {
        @Test
        fun `leaves the following track paused and tells it when the output is lost first`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, damaged = setOf(2))
                player.skips.skip(NEXT)
                runCurrent()

                // Act
                player.unplug()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(3)
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.repository.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
                assertThat(player.notices).containsExactly(onlyOne(2))
            }

        @Test
        fun `tells only the rejection when the system does not let the order sound`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 1, damaged = setOf(2))
                player.engine.isPlaying = false
                player.engine.rejectsAudio = true

                // Act
                player.skips.skip(NEXT)
                player.skips.onScreenOrder()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.currentIndex).isEqualTo(3)
                assertThat(player.rejectedCount).isEqualTo(1)
                assertThat(player.notices).isEmpty()
                assertThat(queue.availabilityOf(trackId(2))).isEqualTo(UNSUPPORTED)
            }

        @Test
        fun `tells the failure of a later order when a previous one was rejected`() =
            runTest {
                // Arrange
                val player = playerUnderTest(queue, index = 0, damaged = setOf(1, 3))
                player.engine.rejectsAudio = true
                player.skips.skip(NEXT)
                player.skips.onScreenOrder()
                advanceUntilIdle()
                player.engine.rejectsAudio = false

                // Act
                player.skips.skip(NEXT)
                player.skips.onScreenOrder()
                advanceUntilIdle()

                // Assert
                assertThat(player.notices).containsExactly(onlyOne(3))
            }
    }

    @Nested
    inner class Abandoned {
        /** P3 has failed and P4, which will fail too, is still being prepared. */
        private fun TestScope.halfway(): PlayerUnderTest =
            playerUnderTest(queue, index = 1, damaged = setOf(2, 3)).also {
                it.finishTrack()
                runCurrent()
            }

        @Test
        fun `tells nothing but keeps the mark when the session is stopped`() =
            runTest {
                // Arrange
                val player = halfway()

                // Act
                player.stops.stop()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.isPlaying).isFalse()
                assertThat(player.notices).isEmpty()
                assertThat(availabilities()).isEqualTo(listOf(AVAILABLE, AVAILABLE, UNSUPPORTED, AVAILABLE, AVAILABLE))
            }

        @Test
        fun `tells nothing but keeps the mark when another queue is played`() =
            runTest {
                // Arrange
                val player = halfway()

                // Act
                player.loadAnotherQueue(damaged = emptySet())
                advanceUntilIdle()

                // Assert
                assertThat(player.notices).isEmpty()
                assertThat(queue.availabilityOf(trackId(2))).isEqualTo(UNSUPPORTED)
            }

        @Test
        fun `tells nothing but keeps the mark when the session is closed`() =
            runTest {
                // Arrange
                val player = halfway()

                // Act
                player.skips.closeSession()
                advanceUntilIdle()

                // Assert
                assertThat(player.engine.itemCount).isEqualTo(0)
                assertThat(player.notices).isEmpty()
                assertThat(queue.availabilityOf(trackId(2))).isEqualTo(UNSUPPORTED)
            }
    }
}
