package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipControls
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TransportControlsTest {
    private fun controlsOf(
        status: PlaybackStatus,
        repeatMode: RepeatMode = RepeatMode.OFF,
        canContinue: Boolean = false,
        isSeekable: Boolean = true,
    ): TransportControls = status.toTransportControls(repeatMode, canContinue, isSeekable)

    @Test
    fun `offers to pause when a track sounds, is being prepared or waits for another app`() {
        // Arrange
        val statuses = listOf(PlaybackStatus.PLAYING, PlaybackStatus.PREPARING, PlaybackStatus.INTERRUPTED)

        // Act
        val toggles = statuses.map { controlsOf(it).toggle }

        // Assert
        assertThat(toggles.distinct()).containsExactly(ToggleAction.PAUSE)
    }

    @Test
    fun `offers to play when the session is paused or stopped`() {
        // Arrange
        val statuses = listOf(PlaybackStatus.PAUSED, PlaybackStatus.STOPPED)

        // Act
        val toggles = statuses.map { controlsOf(it).toggle }

        // Assert
        assertThat(toggles.distinct()).containsExactly(ToggleAction.PLAY)
    }

    @Test
    fun `offers neither to play nor to pause when there is nothing to toggle`() {
        // Arrange
        val statuses = listOf(PlaybackStatus.QUEUE_ENDED, PlaybackStatus.ERROR, PlaybackStatus.IDLE)

        // Act
        val toggles = statuses.map { controlsOf(it).toggle }

        // Assert
        assertThat(toggles.distinct()).containsExactly(ToggleAction.NONE)
    }

    @Test
    fun `offers only previous when the queue has ended with nothing to follow`() {
        // Act
        val skips = controlsOf(PlaybackStatus.QUEUE_ENDED).skips

        // Assert
        assertThat(skips).isEqualTo(SkipControls(isPreviousEnabled = true, isNextEnabled = false))
    }

    @Test
    fun `offers next when an ended queue can go on`() {
        // Act
        val whenRepeating = controlsOf(PlaybackStatus.QUEUE_ENDED, repeatMode = RepeatMode.ALL).skips
        val whenChanged = controlsOf(PlaybackStatus.QUEUE_ENDED, canContinue = true).skips

        // Assert
        assertThat(whenRepeating?.isNextEnabled).isTrue()
        assertThat(whenChanged?.isNextEnabled).isTrue()
    }

    @Test
    fun `allows seeking only when a seekable track sounds, is paused or waits for another app`() {
        // Arrange
        val statuses = PlaybackStatus.entries

        // Act
        val seekable = statuses.filter { controlsOf(it).canSeek }
        val notSeekable = statuses.filter { controlsOf(it, isSeekable = false).canSeek }

        // Assert
        assertThat(seekable)
            .containsExactly(PlaybackStatus.PLAYING, PlaybackStatus.PAUSED, PlaybackStatus.INTERRUPTED)
        assertThat(notSeekable).isEmpty()
    }

    @Test
    fun `shows an active track that does not advance when it is being prepared or waits for another app`() {
        // Arrange
        val statuses = listOf(PlaybackStatus.PREPARING, PlaybackStatus.INTERRUPTED)

        // Act
        val controls = statuses.map { controlsOf(it) }

        // Assert
        assertThat(controls.map { it.isTrackActive }.distinct()).containsExactly(true)
        assertThat(controls.map { it.isAdvancing }.distinct()).containsExactly(false)
    }

    @Test
    fun `offers no skips when there is no session`() {
        // Act
        val controls = controlsOf(PlaybackStatus.IDLE, repeatMode = RepeatMode.ALL)

        // Assert
        assertThat(controls.skips).isNull()
        assertThat(controls.isTrackActive).isFalse()
    }
}
