package com.estebancoloradogonzalez.sonus.service.playback

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PositionTickerTest {
    private var ticks = 0

    @Test
    fun `ticks at least once per second when the track advances`() =
        runTest {
            // Arrange
            val ticker = PositionTicker(backgroundScope) { ticks++ }

            // Act
            ticker.setAdvancing(true)
            advanceTimeBy(TEN_SECONDS_MS)

            // Assert
            assertThat(ticks).isAtLeast(10)
        }

    @Test
    fun `stays still when the track stops advancing`() =
        runTest {
            // Arrange
            val ticker = PositionTicker(backgroundScope) { ticks++ }
            ticker.setAdvancing(true)

            // Act
            ticker.setAdvancing(false)
            advanceTimeBy(TEN_SECONDS_MS)

            // Assert
            assertThat(ticks).isEqualTo(0)
        }

    @Test
    fun `keeps a single rhythm when the same state is repeated`() =
        runTest {
            // Arrange
            val ticker = PositionTicker(backgroundScope) { ticks++ }

            // Act
            repeat(5) { ticker.setAdvancing(true) }
            advanceTimeBy(PositionTicker.INTERVAL_MS + 1)

            // Assert
            assertThat(ticks).isEqualTo(1)
        }

    @Test
    fun `ticks at its own interval when one is given`() =
        runTest {
            // Arrange
            val ticker = PositionTicker(backgroundScope, intervalMs = 5_000) { ticks++ }

            // Act
            ticker.setAdvancing(true)
            advanceTimeBy(TEN_SECONDS_MS)

            // Assert
            assertThat(ticks).isEqualTo(2)
        }

    private companion object {
        const val TEN_SECONDS_MS = 10_100L
    }
}
