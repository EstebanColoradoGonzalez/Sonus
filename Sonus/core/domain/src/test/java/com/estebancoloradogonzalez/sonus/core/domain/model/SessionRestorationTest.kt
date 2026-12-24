package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.builder.SavedSessionBuilder
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SessionRestorationTest {
    @Nested
    inner class CurrentTrack {
        @Test
        fun `keeps the track and the exact position when it can be played`() {
            // Arrange
            val sessions = ResumeStatus.entries.map { SavedSessionBuilder().withStatus(it).build() }

            // Act
            val restorations = sessions.map { it.toRestoration() }

            // Assert
            assertThat(restorations.map { it?.index }.distinct()).containsExactly(1)
            assertThat(restorations.map { it?.positionMs }.distinct()).containsExactly(80_000L)
            assertThat(restorations.map { it?.isAsSaved }.distinct()).containsExactly(true)
        }

        @Test
        fun `goes on at the beginning of the next playable one when it is marked`() {
            // Arrange
            val session = SavedSessionBuilder().withMarked(1, 2).build()

            // Act
            val restoration = session.toRestoration()

            // Assert
            assertThat(restoration).isEqualTo(SessionRestoration(3, 0L, durationMs = 0L, isAsSaved = false))
        }

        @Test
        fun `goes on at the first playable one when none follows, whatever the repeat mode`() {
            // Arrange
            val sessions =
                RepeatMode.entries.map {
                    SavedSessionBuilder().withCurrent(4).withMarked(0, 4).withRepeatMode(it).build()
                }

            // Act
            val indexes = sessions.map { it.toRestoration()?.index }

            // Assert
            assertThat(indexes.distinct()).containsExactly(1)
        }

        @Test
        fun `follows the order the queue plays in when it is shuffled`() {
            // Arrange
            val session = SavedSessionBuilder().withOrder(1, 3, 0, 4, 2).withMarked(1).build()

            // Act
            val restoration = session.toRestoration()

            // Assert
            assertThat(restoration?.index).isEqualTo(3)
        }

        @Test
        fun `starts the next one at its listening point when it has one`() {
            // Arrange
            val session = SavedSessionBuilder().withMarked(1).withListeningPoint(2, positionMs = 120_000).build()

            // Act
            val restoration = session.toRestoration()

            // Assert
            assertThat(restoration?.positionMs).isEqualTo(120_000L)
        }

        @Test
        fun `starts the queue from its first track when the current one is unknown`() {
            // Arrange
            val session = SavedSessionBuilder().withLostCurrent().build()

            // Act
            val restoration = session.toRestoration()

            // Assert
            assertThat(restoration).isEqualTo(SessionRestoration(0, 0L, durationMs = 0L, isAsSaved = false))
        }

        @Test
        fun `restores nothing when no track can be played`() {
            // Arrange
            val sessions =
                listOf(
                    SavedSessionBuilder().withoutTracks().build(),
                    SavedSessionBuilder().withMarked(0, 1, 2, 3, 4).build(),
                )

            // Act
            val restorations = sessions.map { it.toRestoration() }

            // Assert
            assertThat(restorations).containsExactly(null, null)
        }
    }

    @Nested
    inner class StoppedPosition {
        private fun stoppedAt(positionMs: Long): SavedSessionBuilder =
            SavedSessionBuilder().withStatus(ResumeStatus.STOPPED).withPosition(positionMs)

        @Test
        fun `goes back to the beginning when the file is now shorter`() {
            // Arrange
            val session = stoppedAt(240_000).withDuration(120_000).build()

            // Act
            val restoration = session.toRestoration()

            // Assert
            assertThat(restoration).isEqualTo(SessionRestoration(1, 0L, durationMs = 120_000, isAsSaved = false))
        }

        @Test
        fun `stays at the end when both durations differ in milliseconds`() {
            // Arrange
            val positions = listOf(244_960L, 245_000L, 245_040L)

            // Act
            val restorations = positions.map { stoppedAt(it).build().toRestoration() }

            // Assert
            assertThat(restorations.map { it?.positionMs }).containsExactlyElementsIn(positions).inOrder()
            assertThat(restorations.map { it?.durationMs }).containsExactlyElementsIn(positions).inOrder()
        }

        @Test
        fun `keeps the position when the duration is unknown`() {
            // Arrange
            val session = stoppedAt(80_000).withDuration(0).build()

            // Act
            val restoration = session.toRestoration()

            // Assert
            assertThat(restoration?.positionMs).isEqualTo(80_000L)
        }
    }

    @Nested
    inner class PausedPosition {
        @Test
        fun `keeps the position when it is up to the very end of the file`() {
            // Arrange
            val positions = listOf(0L, 80_000L, DURATION_MS)

            // Act
            val restored = positions.map { restorablePositionMs(it, DURATION_MS, isSeekable = true) }

            // Assert
            assertThat(restored).containsExactlyElementsIn(positions).inOrder()
        }

        @Test
        fun `goes back to the beginning when the file is shorter or does not allow seeking`() {
            // Arrange
            val positionMs = 80_000L

            // Act
            val shorter = restorablePositionMs(positionMs, durationMs = 60_000, isSeekable = true)
            val fixed = restorablePositionMs(positionMs, DURATION_MS, isSeekable = false)

            // Assert
            assertThat(listOf(shorter, fixed)).containsExactly(0L, 0L)
        }
    }

    private companion object {
        const val DURATION_MS = 245_000L
    }
}
