package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** `resolveSkips` and `resolveResume` with repetition (US-018). Queue positions are zero-based: P1 is 0. */
class SkipResolutionRepeatTest {
    private fun ended(index: Int) = SkipOrigin(index, positionMs = 0, isQueueEnded = true)

    private fun skip(
        mode: RepeatMode,
        from: SkipOrigin,
        vararg skips: SkipDirection,
        unplayable: Set<Int> = emptySet(),
    ) = resolveSkips(from, skips.toList(), List(QUEUE_SIZE) { it !in unplayable }, mode)

    private fun moved(index: Int) = SkipResolution.PlayTrack(index, fromStart = false)

    private fun restarted(index: Int) = SkipResolution.PlayTrack(index, fromStart = true)

    @Nested
    inner class WholeQueue {
        private fun skipAll(
            from: SkipOrigin,
            vararg skips: SkipDirection,
            unplayable: Set<Int> = emptySet(),
        ) = skip(RepeatMode.ALL, from, *skips, unplayable = unplayable)

        @Test
        fun `goes to the first track when next is requested on the last one`() {
            // Arrange
            val origin = SkipOrigin(4, 60_000)

            // Act
            val resolution = skipAll(origin, NEXT)

            // Assert
            assertThat(resolution).isEqualTo(moved(0))
        }

        @Test
        fun `goes to the last track when previous is requested early on the first one`() {
            // Arrange
            val origin = SkipOrigin(0, 2_000)

            // Act
            val resolution = skipAll(origin, PREVIOUS)

            // Assert
            assertThat(resolution).isEqualTo(moved(4))
        }

        @Test
        fun `restarts the first track when previous is requested past the threshold`() {
            // Arrange
            val origin = SkipOrigin(0, 10_000)

            // Act
            val resolution = skipAll(origin, PREVIOUS)

            // Assert
            assertThat(resolution).isEqualTo(restarted(0))
        }

        @Test
        fun `counts taps one by one when a burst crosses an edge`() {
            // Arrange
            val fourth = SkipOrigin(3, 60_000)
            val firstJustStarted = SkipOrigin(0, 2_000)
            val firstAdvanced = SkipOrigin(0, 10_000)

            // Act
            val resolutions =
                listOf(
                    skipAll(fourth, NEXT, NEXT, NEXT),
                    skipAll(firstJustStarted, PREVIOUS, PREVIOUS),
                    skipAll(firstAdvanced, PREVIOUS, PREVIOUS),
                )

            // Assert
            assertThat(resolutions).containsExactly(moved(1), moved(3), moved(4)).inOrder()
        }

        @Test
        fun `keeps the direction through the edge when tracks cannot be played`() {
            // Arrange
            val last = SkipOrigin(4, 60_000)
            val first = SkipOrigin(0, 2_000)

            // Act
            val resolutions =
                listOf(
                    skipAll(last, NEXT, unplayable = setOf(0)),
                    skipAll(first, PREVIOUS, unplayable = setOf(4)),
                )

            // Assert
            assertThat(resolutions).containsExactly(moved(1), moved(3)).inOrder()
        }

        @Test
        fun `restarts the track when it is the only playable one`() {
            // Arrange
            val origin = SkipOrigin(2, 1_000)
            val others = setOf(0, 1, 3, 4)

            // Act
            val resolutions = listOf(NEXT, PREVIOUS).map { skipAll(origin, it, unplayable = others) }

            // Assert
            assertThat(resolutions).containsExactly(restarted(2), restarted(2))
        }

        @Test
        fun `ends the queue where it was when nothing can be played`() {
            // Arrange
            val origin = SkipOrigin(2, 1_000)
            val everything = setOf(0, 1, 2, 3, 4)

            // Act
            val resolutions = listOf(NEXT, PREVIOUS).map { skipAll(origin, it, unplayable = everything) }

            // Assert
            assertThat(resolutions).containsExactly(SkipResolution.EndQueue(2), SkipResolution.EndQueue(2))
        }

        @Test
        fun `plays the first playable track when next is requested after the end`() {
            // Arrange
            val origin = ended(4)

            // Act
            val resolution = skipAll(origin, NEXT, unplayable = setOf(0))

            // Assert
            assertThat(resolution).isEqualTo(moved(1))
        }

        @Test
        fun `plays the last track from the start when previous is requested after the end`() {
            // Arrange
            val origin = ended(4)

            // Act
            val resolution = skipAll(origin, PREVIOUS)

            // Assert
            assertThat(resolution).isEqualTo(restarted(4))
        }

        @Test
        fun `goes back through the edge when the ended track cannot be played`() {
            // Arrange
            val origin = ended(1)

            // Act
            val resolution = skipAll(origin, PREVIOUS, unplayable = setOf(0, 1))

            // Assert
            assertThat(resolution).isEqualTo(restarted(4))
        }

        @Test
        fun `asks for a check when the track across the edge is unknown`() {
            // Arrange
            val unknown = List<Boolean?>(QUEUE_SIZE) { null }

            // Act
            val resolution = resolveSkips(SkipOrigin(4, 0), listOf(NEXT), unknown, RepeatMode.ALL)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.NeedsCheck(0))
        }
    }

    @Nested
    inner class OneTrack {
        @Test
        fun `resolves skips like without repetition when one track repeats`() {
            // Arrange
            val origins = listOf(SkipOrigin(0, 2_000), SkipOrigin(2, 10_000), SkipOrigin(4, 60_000), ended(4))
            val cases = origins.flatMap { origin -> listOf(origin to NEXT, origin to PREVIOUS) }

            // Act
            val resolutions = cases.map { (origin, direction) -> skip(RepeatMode.ONE, origin, direction) }

            // Assert
            assertThat(resolutions)
                .isEqualTo(cases.map { (origin, direction) -> skip(RepeatMode.OFF, origin, direction) })
        }
    }

    @Nested
    inner class Resuming {
        private fun resume(
            index: Int,
            mode: RepeatMode,
            isAtEnd: Boolean = false,
            unplayable: Set<Int> = emptySet(),
        ) = resolveResume(index, isAtEnd, List(QUEUE_SIZE) { it !in unplayable }, mode)

        @Test
        fun `continues the same track when it can still be played`() {
            // Arrange
            val modes = RepeatMode.entries

            // Act
            val resolutions = modes.map { resume(index = 4, it) }

            // Assert
            assertThat(resolutions.distinct()).containsExactly(SkipResolution.ContinueTrack(4))
        }

        @Test
        fun `enters the first track when the last one is gone and the whole queue repeats`() {
            // Arrange
            val gone = setOf(4)

            // Act
            val resolution = resume(index = 4, RepeatMode.ALL, unplayable = gone)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.EnterTrack(0))
        }

        @Test
        fun `enters the following track when the stopped one is gone and one track repeats`() {
            // Arrange
            val gone = setOf(2)

            // Act
            val resolution = resume(index = 2, RepeatMode.ONE, unplayable = gone)

            // Assert
            assertThat(resolution).isEqualTo(SkipResolution.EnterTrack(3))
        }

        @Test
        fun `applies the natural end when it was stopped at the end of the last track`() {
            // Arrange
            val modes = listOf(RepeatMode.ALL, RepeatMode.ONE)

            // Act
            val resolutions = modes.map { resume(index = 4, it, isAtEnd = true) }

            // Assert
            assertThat(resolutions)
                .containsExactly(SkipResolution.EnterTrack(0), SkipResolution.EnterTrack(4))
                .inOrder()
        }
    }

    private companion object {
        const val QUEUE_SIZE = 5
    }
}
