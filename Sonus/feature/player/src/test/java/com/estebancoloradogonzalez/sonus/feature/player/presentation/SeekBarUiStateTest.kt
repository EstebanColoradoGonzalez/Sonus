package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class SeekBarUiStateTest {
    private val playing =
        NowPlayingState.IDLE.copy(
            status = PlaybackStatus.PLAYING,
            positionMs = 74_000,
            durationMs = 222_000,
            isSeekable = true,
        )

    @Test
    fun `is enabled at the live position when playing or paused`() {
        // Arrange
        val statuses = listOf(PlaybackStatus.PLAYING, PlaybackStatus.PAUSED)

        // Act
        val bars = statuses.map { playing.copy(status = it).toSeekBarUiState() }

        // Assert
        assertThat(bars.distinct()).containsExactly(SeekBarUiState(74_000, 222_000, isEnabled = true))
    }

    @Test
    fun `can be moved when the track waits for another app`() {
        // Act
        val bar = playing.copy(status = PlaybackStatus.INTERRUPTED).toSeekBarUiState()

        // Assert
        assertThat(bar).isEqualTo(SeekBarUiState(74_000, 222_000, isEnabled = true))
    }

    @Test
    fun `is hidden when there is no session`() {
        // Act
        val bar = NowPlayingState.IDLE.toSeekBarUiState()

        // Assert
        assertThat(bar).isNull()
    }

    @Test
    fun `is disabled at the initial position when a track is being prepared`() {
        // Arrange
        val state = playing.copy(status = PlaybackStatus.PREPARING, positionMs = 750_000, durationMs = 2_700_000)

        // Act
        val bar = state.toSeekBarUiState()

        // Assert
        assertThat(bar).isEqualTo(SeekBarUiState(750_000, 2_700_000, isEnabled = false))
    }

    @Test
    fun `is disabled at the saved position when the session is stopped`() {
        // Act
        val bar = playing.copy(status = PlaybackStatus.STOPPED, isSeekable = false).toSeekBarUiState()

        // Assert
        assertThat(bar).isEqualTo(SeekBarUiState(74_000, 222_000, isEnabled = false))
        assertThat(bar?.fraction).isGreaterThan(0f)
    }

    @Test
    fun `is disabled at the start when the queue ended or the track failed`() {
        // Arrange
        val statuses = listOf(PlaybackStatus.QUEUE_ENDED, PlaybackStatus.ERROR)

        // Act
        val bars = statuses.map { playing.copy(status = it).toSeekBarUiState() }

        // Assert
        assertThat(bars.distinct()).containsExactly(SeekBarUiState(0, 222_000, isEnabled = false))
    }

    @Test
    fun `stays at the start with the elapsed time running when the duration is unknown`() {
        // Act
        val bar = playing.copy(durationMs = 0).toSeekBarUiState()

        // Assert
        assertThat(bar).isEqualTo(SeekBarUiState(74_000, durationMs = 0, isEnabled = false))
        assertThat(bar?.fraction).isEqualTo(0f)
        assertThat(bar?.elapsedTime).isEqualTo("1:14")
        assertThat(bar?.totalTime).isNull()
    }

    @Test
    fun `is disabled but advances when the file does not allow seeking`() {
        // Act
        val bar = playing.copy(isSeekable = false).toSeekBarUiState()

        // Assert
        assertThat(bar).isEqualTo(SeekBarUiState(74_000, 222_000, isEnabled = false))
        assertThat(bar?.fraction).isGreaterThan(0f)
    }
}
