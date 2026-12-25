package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class MiniPlayerUiStateTest {
    private val playing =
        NowPlayingState.IDLE.copy(
            status = PlaybackStatus.PLAYING,
            currentTrack = TrackViewBuilder().build(),
            positionMs = 60_000,
            durationMs = 240_000,
            queueSize = 5,
            isSeekable = true,
        )

    private val ended = playing.copy(status = PlaybackStatus.QUEUE_ENDED)

    @Test
    fun `shows the artwork of the track only when its file carries one`() {
        // Arrange
        val tracks = listOf(TrackViewBuilder().withEmbeddedArtwork().build(), TrackViewBuilder().build(), null)

        // Act
        val artworks = tracks.map { playing.copy(currentTrack = it).toMiniPlayerUiState()?.artwork }

        // Assert
        assertThat(artworks).containsExactly(ArtworkSource("content://track/2", 7), null, null).inOrder()
    }

    @Test
    fun `shows the track, its progress and both buttons when it is playing`() {
        // Act
        val miniPlayer = playing.toMiniPlayerUiState()

        // Assert
        assertThat(miniPlayer).isEqualTo(
            MiniPlayerUiState(
                title = "Mi Primer Día Sin Ti",
                artistName = "Enanitos Verdes",
                artwork = null,
                progress = 0.25f,
                toggleAction = ToggleAction.PAUSE,
                isNextEnabled = true,
            ),
        )
    }

    @Test
    fun `is hidden only when there is no session`() {
        // Act
        val hidden = PlaybackStatus.entries.filter { playing.copy(status = it).toMiniPlayerUiState() == null }

        // Assert
        assertThat(hidden).containsExactly(PlaybackStatus.IDLE)
    }

    @Nested
    inner class Buttons {
        @Test
        fun `offers the central button of the full player when the status changes`() {
            // Arrange
            val statuses = PlaybackStatus.entries - PlaybackStatus.IDLE

            // Act
            val actions = statuses.associateWith { playing.copy(status = it).toMiniPlayerUiState()?.toggleAction }

            // Assert
            assertThat(actions).containsExactly(
                PlaybackStatus.PLAYING,
                ToggleAction.PAUSE,
                PlaybackStatus.PREPARING,
                ToggleAction.PAUSE,
                PlaybackStatus.INTERRUPTED,
                ToggleAction.PAUSE,
                PlaybackStatus.PAUSED,
                ToggleAction.PLAY,
                PlaybackStatus.STOPPED,
                ToggleAction.PLAY,
                PlaybackStatus.ERROR,
                ToggleAction.NONE,
                PlaybackStatus.QUEUE_ENDED,
                ToggleAction.NONE,
            )
        }

        @Test
        fun `disables next only when the queue ended`() {
            // Arrange
            val statuses = PlaybackStatus.entries - PlaybackStatus.IDLE

            // Act
            val disabled =
                statuses.filter { playing.copy(status = it).toMiniPlayerUiState()?.isNextEnabled == false }

            // Assert
            assertThat(disabled).containsExactly(PlaybackStatus.QUEUE_ENDED)
        }

        @Test
        fun `enables next when the ended queue repeats as a whole`() {
            // Act
            val enabledModes =
                RepeatMode.entries.filter { ended.copy(repeatMode = it).toMiniPlayerUiState()?.isNextEnabled == true }

            // Assert
            assertThat(enabledModes).containsExactly(RepeatMode.ALL)
        }

        @Test
        fun `enables next when a track can follow the ended queue`() {
            // Act
            val miniPlayer = ended.copy(canContinueQueue = true).toMiniPlayerUiState()

            // Assert
            assertThat(miniPlayer?.isNextEnabled).isTrue()
        }
    }

    @Nested
    inner class Progress {
        @Test
        fun `is at the saved position when the session is stopped`() {
            // Act
            val miniPlayer = playing.copy(status = PlaybackStatus.STOPPED).toMiniPlayerUiState()

            // Assert
            assertThat(miniPlayer?.progress).isEqualTo(0.25f)
        }

        @Test
        fun `is at the start when the queue ended or the track failed`() {
            // Arrange
            val statuses = listOf(PlaybackStatus.QUEUE_ENDED, PlaybackStatus.ERROR)

            // Act
            val progress = statuses.map { playing.copy(status = it).toMiniPlayerUiState()?.progress }

            // Assert
            assertThat(progress).containsExactly(0f, 0f)
        }

        @Test
        fun `is hidden when the duration is unknown`() {
            // Act
            val miniPlayer = playing.copy(durationMs = 0).toMiniPlayerUiState()

            // Assert
            assertThat(miniPlayer).isNotNull()
            assertThat(miniPlayer?.progress).isNull()
        }
    }

    @Nested
    inner class MissingData {
        @Test
        fun `leaves out the title and the artist when they are absent or blank`() {
            // Arrange
            val tracks =
                listOf(
                    TrackViewBuilder().withTitle(null).withArtistName("").build(),
                    TrackViewBuilder().withTitle(" ").withArtistName(" ").build(),
                )

            // Act
            val texts =
                tracks
                    .map { playing.copy(currentTrack = it).toMiniPlayerUiState() }
                    .map { it?.title to it?.artistName }

            // Assert
            assertThat(texts).containsExactly(null to null, null to null)
        }

        @Test
        fun `stays with its buttons when the current track left the library`() {
            // Act
            val miniPlayer = playing.copy(currentTrack = null).toMiniPlayerUiState()

            // Assert
            assertThat(miniPlayer).isEqualTo(
                MiniPlayerUiState(
                    title = null,
                    artistName = null,
                    artwork = null,
                    progress = 0.25f,
                    toggleAction = ToggleAction.PAUSE,
                    isNextEnabled = true,
                ),
            )
        }
    }
}
