package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    private val observeNowPlaying = mockk<ObserveNowPlayingUseCase>()
    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val track =
        TrackView(
            id = 40,
            uri = "content://track/40",
            title = "Bohemian Rhapsody",
            artistId = 20,
            artistName = "Queen",
            albumId = 30,
            albumName = "Opera",
            genreId = 10,
            genreName = "Rock",
            contentType = ContentType.MUSIC,
            trackNumber = 1,
            durationMs = 5000,
            hasEmbeddedArtwork = true,
            availability = TrackAvailability.AVAILABLE,
        )

    @Test
    fun `projects the now playing state emitted by the engine`() =
        runTest {
            // Arrange
            val state =
                NowPlayingState(
                    status = PlaybackStatus.PLAYING,
                    currentTrack = track,
                    positionMs = 1000,
                    durationMs = 5000,
                    repeatMode = RepeatMode.OFF,
                    shuffleEnabled = false,
                    queueSize = 3,
                )
            every { observeNowPlaying() } returns flowOf(state)
            val viewModel = PlayerViewModel(observeNowPlaying)

            // Act — a subscriber activates the WhileSubscribed stream
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(state)
        }

    @Test
    fun `starts idle before the engine emits`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()

            // Act
            val viewModel = PlayerViewModel(observeNowPlaying)

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(NowPlayingState.IDLE)
        }
}
