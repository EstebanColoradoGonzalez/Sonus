package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.PREVIOUS
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/**
 * `resolveSkips` from a queue that ended at P5 before a track was added (US-020 RN-06). Queue positions are
 * zero-based: P5 is 4 and the added track is 5.
 */
class SkipResolutionEnqueueTest {
    private fun skip(
        mode: RepeatMode,
        directions: List<SkipDirection> = listOf(NEXT),
        playability: List<Boolean?> = List(6) { true },
        order: QueueOrder = QueueOrder.sequential(6),
    ) = resolveSkips(
        SkipOrigin(index = 4, positionMs = 0, isQueueEnded = true, canContinue = true),
        directions,
        playability,
        mode,
        order,
    )

    @Test
    fun `goes on with the added track when next is requested in any repeat mode`() {
        // Arrange
        val modes = RepeatMode.entries

        // Act
        val resolutions = modes.map { skip(it) }

        // Assert
        assertThat(resolutions.distinct()).containsExactly(SkipResolution.PlayTrack(5, fromStart = false))
    }

    @Test
    fun `goes on with the first track that follows when the order changed after the end`() {
        // Arrange
        val order = QueueOrder(listOf(4, 1, 3, 0, 2, 5))

        // Act
        val resolution = skip(RepeatMode.OFF, order = order)

        // Assert
        assertThat(resolution).isEqualTo(SkipResolution.PlayTrack(1, fromStart = false))
    }

    @Test
    fun `follows the rules of an ended queue when nothing after it can be played`() {
        // Arrange
        val playability = List(6) { it != 5 }

        // Act
        val resolutions = RepeatMode.entries.associateWith { skip(it, playability = playability) }

        // Assert
        assertThat(resolutions)
            .containsExactly(
                RepeatMode.OFF,
                SkipResolution.EndQueue(4),
                RepeatMode.ONE,
                SkipResolution.EndQueue(4),
                RepeatMode.ALL,
                SkipResolution.PlayTrack(0, fromStart = false),
            )
    }

    @Test
    fun `restarts the last track when previous is requested`() {
        // Arrange
        val directions = listOf(PREVIOUS)

        // Act
        val resolution = skip(RepeatMode.OFF, directions)

        // Assert
        assertThat(resolution).isEqualTo(SkipResolution.PlayTrack(4, fromStart = true))
    }
}
