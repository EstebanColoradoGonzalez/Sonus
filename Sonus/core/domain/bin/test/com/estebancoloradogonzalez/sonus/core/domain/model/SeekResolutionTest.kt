package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class SeekResolutionTest {
    @Test
    fun `repositions the track when the target is before the end`() {
        // Act
        val outcomes = listOf(true, false).map { resolveSeek(148_000, DURATION_MS, isPlaying = it) }

        // Assert
        assertThat(outcomes.distinct()).containsExactly(SeekResolution.Reposition(148_000))
    }

    @Test
    fun `goes to the start when the target is before it`() {
        // Act
        val outcome = resolveSeek(-5_000, DURATION_MS, isPlaying = false)

        // Assert
        assertThat(outcome).isEqualTo(SeekResolution.Reposition(0))
    }

    @Test
    fun `holds at the end when the target reaches or exceeds it while paused`() {
        // Act
        val outcomes = listOf(DURATION_MS, DURATION_MS + 5_000).map { resolveSeek(it, DURATION_MS, isPlaying = false) }

        // Assert
        assertThat(outcomes.distinct()).containsExactly(SeekResolution.HoldAtEnd)
    }

    @Test
    fun `completes the track when the target reaches the end while playing`() {
        // Act
        val outcome = resolveSeek(DURATION_MS, DURATION_MS, isPlaying = true)

        // Assert
        assertThat(outcome).isEqualTo(SeekResolution.CompleteTrack)
    }

    @Test
    fun `has no end when the duration is unknown`() {
        // Act
        val isEnd = isTrackEnd(positionMs = 60_000, durationMs = 0)

        // Assert
        assertThat(isEnd).isFalse()
    }

    private companion object {
        const val DURATION_MS = 222_000L
    }
}
