package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Queue positions are zero-based: P1 is 0 and P5 is 4. */
class SkipResolutionTest {
    private fun at(
        index: Int,
        positionMs: Long = 0,
    ) = SkipOrigin(index, positionMs)

    private fun ended(index: Int) = SkipOrigin(index, positionMs = 0, isQueueEnded = true)

    private fun assertPlays(
        index: Int,
        from: SkipOrigin,
        vararg skips: SkipDirection,
        unplayable: Set<Int> = emptySet(),
    ) = assertResolves(SkipResolution.PlayTrack(index, fromStart = false), from, skips.toList(), unplayable)

    private fun assertRestarts(
        index: Int,
        from: SkipOrigin,
        vararg skips: SkipDirection,
        unplayable: Set<Int> = emptySet(),
    ) = assertResolves(SkipResolution.PlayTrack(index, fromStart = true), from, skips.toList(), unplayable)

    private fun assertEnds(
        lastPlayable: Int,
        from: SkipOrigin,
        vararg skips: SkipDirection,
        unplayable: Set<Int> = emptySet(),
    ) = assertResolves(SkipResolution.EndQueue(lastPlayable), from, skips.toList(), unplayable)

    private fun assertResolves(
        expected: SkipResolution,
        origin: SkipOrigin,
        skips: List<SkipDirection>,
        unplayable: Set<Int>,
    ) {
        // Arrange
        val playability = List(QUEUE_SIZE) { it !in unplayable }

        // Act
        val resolution = resolveSkips(origin, skips, playability)

        // Assert
        assertThat(resolution).isEqualTo(expected)
    }

    @Nested
    inner class Resuming {
        private fun resume(
            index: Int,
            isAtEnd: Boolean = false,
            unplayable: Set<Int> = emptySet(),
        ) = resolveResume(index, isAtEnd, playability = List(QUEUE_SIZE) { it !in unplayable })

        @Test
        fun `continues the same track when it can still be played`() {
            // Act
            val resolution = resume(index = 2)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.ContinueTrack(2))
        }

        @Test
        fun `asks for a check when the playability of the track is unknown`() {
            // Act
            val resolution = resolveResume(index = 2, isAtEnd = false, playability = List(QUEUE_SIZE) { null })

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.NeedsCheck(2))
        }

        @Test
        fun `enters the next playable track when the stopped one is gone`() {
            // Act
            val resolution = resume(index = 2, unplayable = setOf(2, 3))

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.EnterTrack(4))
        }

        @Test
        fun `ends the queue at the last playable track when the last one is gone`() {
            // Act
            val resolution = resume(index = 4, unplayable = setOf(4))

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.EndQueue(3))
        }

        @Test
        fun `enters the next track when it was stopped at its end`() {
            // Act
            val resolution = resume(index = 1, isAtEnd = true)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.EnterTrack(2))
        }

        @Test
        fun `ends the queue when the last track was stopped at its end`() {
            // Act
            val resolution = resume(index = 4, isAtEnd = true)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.EndQueue(4))
        }
    }

    @Nested
    inner class SingleSkip {
        @Test
        fun `moves to the following track when next is requested`() = assertPlays(index = 1, from = at(0), NEXT)

        @Test
        fun `goes back when the position is exactly the threshold`() =
            assertPlays(index = 1, from = at(2, positionMs = 3_000), PREVIOUS)

        @Test
        fun `restarts the track when the position is just past the threshold`() =
            assertRestarts(index = 2, from = at(2, positionMs = 3_001), PREVIOUS)

        @Test
        fun `restarts the first track when there is nothing before it`() =
            assertRestarts(index = 0, from = at(0, positionMs = 2_000), PREVIOUS)

        @Test
        fun `ends the queue when next is requested on the last track`() =
            assertEnds(lastPlayable = 4, from = at(4, positionMs = 60_000), NEXT)

        @Test
        fun `keeps the queue ended when next is requested after the end`() =
            assertEnds(lastPlayable = 4, from = ended(4), NEXT)

        @Test
        fun `restarts the last track when previous is requested after the end`() =
            assertRestarts(index = 4, from = ended(4), PREVIOUS)
    }

    @Nested
    inner class UnplayableTracks {
        @Test
        fun `passes over the unplayable track when moving forward`() =
            assertPlays(index = 3, from = at(1), NEXT, unplayable = setOf(2))

        @Test
        fun `passes over every unplayable track when moving back`() =
            assertPlays(index = 0, from = at(3), PREVIOUS, unplayable = setOf(1, 2))

        @Test
        fun `restarts the current track when nothing playable is left behind`() =
            assertRestarts(index = 2, from = at(2), PREVIOUS, unplayable = setOf(0, 1))

        @Test
        fun `ends the queue at the current track when nothing playable is left ahead`() =
            assertEnds(lastPlayable = 3, from = at(3), NEXT, unplayable = setOf(4))

        @Test
        fun `ends the queue at an earlier track when the current one is unplayable`() =
            assertEnds(lastPlayable = 3, from = at(4), NEXT, unplayable = setOf(4))

        @Test
        fun `requests a check when the playability of the candidate is unknown`() {
            // Arrange
            val playability = listOf(true, null, null)

            // Act
            val resolution = resolveSkips(at(0), listOf(NEXT, NEXT), playability)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.NeedsCheck(1))
        }
    }

    @Nested
    inner class Bursts {
        @Test
        fun `advances one track per skip when next is repeated`() =
            assertPlays(index = 3, from = at(0), NEXT, NEXT, NEXT)

        @Test
        fun `does not spend a skip when a track is unplayable`() =
            assertPlays(index = 3, from = at(0), NEXT, NEXT, unplayable = setOf(1))

        @Test
        fun `goes back one track per skip when under the threshold`() =
            assertPlays(index = 0, from = at(3, positionMs = 2_000), PREVIOUS, PREVIOUS, PREVIOUS)

        @Test
        fun `spends only the first skip restarting when past the threshold`() =
            assertPlays(index = 1, from = at(3, positionMs = 60_000), PREVIOUS, PREVIOUS, PREVIOUS)

        @Test
        fun `ends the queue when there are more skips than tracks ahead`() =
            assertEnds(lastPlayable = 4, from = at(3), NEXT, NEXT, NEXT)

        @Test
        fun `restarts the first track when there are more skips than tracks behind`() =
            assertRestarts(index = 0, from = at(1, positionMs = 2_000), PREVIOUS, PREVIOUS, PREVIOUS)

        @Test
        fun `applies the skips in order when directions are mixed`() =
            assertPlays(index = 2, from = at(1), NEXT, NEXT, PREVIOUS)
    }

    private companion object {
        const val QUEUE_SIZE = 5
    }
}
