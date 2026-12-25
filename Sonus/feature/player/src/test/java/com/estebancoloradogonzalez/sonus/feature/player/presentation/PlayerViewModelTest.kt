package com.estebancoloradogonzalez.sonus.feature.player.presentation

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CycleRepeatModeUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveRejectedOrdersUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveSkipNoticesUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SeekToUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SkipToNextUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SkipToPreviousUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.StopPlaybackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.TogglePlayPauseUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ToggleShuffleUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    private val observeNowPlaying = mockk<ObserveNowPlayingUseCase>()
    private val observeRejectedOrders = mockk<ObserveRejectedOrdersUseCase>()
    private val observeSkipNotices = mockk<ObserveSkipNoticesUseCase>()
    private val togglePlayPause = mockk<TogglePlayPauseUseCase>(relaxed = true)
    private val skipToNext = mockk<SkipToNextUseCase>(relaxed = true)
    private val skipToPrevious = mockk<SkipToPreviousUseCase>(relaxed = true)
    private val seekTo = mockk<SeekToUseCase>(relaxed = true)
    private val stopPlayback = mockk<StopPlaybackUseCase>(relaxed = true)
    private val cycleRepeatMode = mockk<CycleRepeatModeUseCase>(relaxed = true)
    private val toggleShuffle = mockk<ToggleShuffleUseCase>(relaxed = true)
    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { observeRejectedOrders() } returns emptyFlow()
        every { observeSkipNotices() } returns emptyFlow()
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
            fileLastModifiedMs = 1,
        )

    private val playing =
        NowPlayingState(
            status = PlaybackStatus.PLAYING,
            currentTrack = track,
            positionMs = 74_000,
            durationMs = 222_000,
            repeatMode = RepeatMode.OFF,
            shuffleEnabled = false,
            queueSize = 3,
            isSeekable = true,
            playthroughId = 7,
        )

    @Test
    fun `projects the now playing state emitted by the engine`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns flowOf(playing)
            val viewModel = playerViewModel()

            // Act — a subscriber activates the WhileSubscribed stream
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(playing)
        }

    @Test
    fun `starts idle before the engine emits`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()

            // Act
            val viewModel = playerViewModel()

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(NowPlayingState.IDLE.copy(isRestoring = true))
        }

    @Test
    fun `relays the play pause tap to the engine`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            coEvery { togglePlayPause() } returns Unit
            val viewModel = playerViewModel()

            // Act
            viewModel.onTogglePlayPause()

            // Assert
            coVerify(exactly = 1) { togglePlayPause() }
        }

    @Test
    fun `relays every tap when repeat is tapped several times`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            val viewModel = playerViewModel()

            // Act
            repeat(3) { viewModel.onCycleRepeatMode() }

            // Assert
            coVerify(exactly = 3) { cycleRepeatMode() }
        }

    @Test
    fun `relays every tap when shuffle is tapped several times`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            val viewModel = playerViewModel()

            // Act
            repeat(3) { viewModel.onToggleShuffle() }

            // Assert
            coVerify(exactly = 3) { toggleShuffle() }
        }

    @Test
    fun `skips to the next track when next is tapped`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            val viewModel = playerViewModel()

            // Act
            viewModel.onSkipToNext()

            // Assert
            coVerify(exactly = 1) { skipToNext() }
        }

    @Test
    fun `skips to the previous track when previous is tapped`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            val viewModel = playerViewModel()

            // Act
            viewModel.onSkipToPrevious()

            // Assert
            coVerify(exactly = 1) { skipToPrevious() }
        }

    @Test
    fun `stops the engine when stop is tapped`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            val viewModel = playerViewModel()

            // Act
            viewModel.onStop()

            // Assert
            coVerify(exactly = 1) { stopPlayback() }
        }

    @Nested
    inner class Seeking {
        private val engine = MutableStateFlow(playing)

        @Test
        fun `shows the target without moving the engine when the bar is dragged`() =
            whileObserved { viewModel ->
                // Act
                viewModel.onSeekStart(80_000)
                viewModel.onSeekMove(148_000)
                engine.value = playing.copy(positionMs = 75_000)

                // Assert
                assertThat(expectMostRecentItem()?.positionMs).isEqualTo(148_000L)
                coVerify(exactly = 0) { seekTo(any()) }
            }

        @Test
        fun `seeks once to the last target when the bar is released`() =
            whileObserved { viewModel ->
                // Act
                viewModel.onSeekStart(80_000)
                viewModel.onSeekMove(148_000)
                viewModel.onSeekRelease()

                // Assert
                coVerify(exactly = 1) { seekTo(any()) }
                coVerify { seekTo(PlayerCommand.SeekTo(positionMs = 148_000, playthroughId = 7)) }
            }

        @Test
        fun `seeks to the touched point when the bar is tapped`() =
            whileObserved { viewModel ->
                // Act
                viewModel.onSeekStart(180_000)
                viewModel.onSeekRelease()

                // Assert
                coVerify(exactly = 1) { seekTo(PlayerCommand.SeekTo(positionMs = 180_000, playthroughId = 7)) }
            }

        @Test
        fun `keeps showing the target when the engine has not reached it yet`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(148_000)
                viewModel.onSeekRelease()

                // Act
                engine.value = playing.copy(positionMs = 74_500)

                // Assert
                assertThat(expectMostRecentItem()?.positionMs).isEqualTo(148_000L)
            }

        @Test
        fun `follows the engine again when it reaches the target`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(148_000)
                viewModel.onSeekRelease()

                // Act
                engine.value = playing.copy(positionMs = 148_000)
                engine.value = playing.copy(positionMs = 150_500)

                // Assert
                assertThat(expectMostRecentItem()?.positionMs).isEqualTo(150_500L)
            }

        @Test
        fun `returns to the live position when the engine drops the seek`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(148_000)
                viewModel.onSeekRelease()

                // Act
                dispatcher.scheduler.advanceTimeBy(2_000)

                // Assert
                assertThat(expectMostRecentItem()?.positionMs).isEqualTo(74_000L)
            }

        @Test
        fun `moves nothing when the track changes or restarts during the drag`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(150_000)

                // Act
                engine.value = playing.copy(positionMs = 0, playthroughId = 8)
                viewModel.onSeekMove(151_000)
                viewModel.onSeekRelease()

                // Assert
                assertThat(expectMostRecentItem()?.positionMs).isEqualTo(0L)
                coVerify(exactly = 0) { seekTo(any()) }
            }

        @Test
        fun `moves nothing when the bar was unavailable for a moment during the drag`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(150_000)

                // Act
                engine.value = playing.copy(status = PlaybackStatus.PREPARING)
                engine.value = playing
                viewModel.onSeekRelease()

                // Assert
                coVerify(exactly = 0) { seekTo(any()) }
            }

        @Test
        fun `moves nothing when playback is stopped during the drag`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(80_000)
                viewModel.onSeekMove(148_000)

                // Act
                engine.value = playing.copy(status = PlaybackStatus.STOPPED, isSeekable = false)
                viewModel.onSeekRelease()

                // Assert
                assertThat(expectMostRecentItem()).isEqualTo(SeekBarUiState(74_000, 222_000, isEnabled = false))
                coVerify(exactly = 0) { seekTo(any()) }
            }

        @Test
        fun `moves nothing when the gesture is interrupted`() =
            whileObserved { viewModel ->
                // Arrange
                viewModel.onSeekStart(150_000)

                // Act
                viewModel.onSeekCancel()

                // Assert
                assertThat(expectMostRecentItem()?.positionMs).isEqualTo(74_000L)
                coVerify(exactly = 0) { seekTo(any()) }
            }

        @Test
        fun `ignores the gesture when the bar is disabled`() =
            whileObserved { viewModel ->
                // Arrange
                engine.value = playing.copy(isSeekable = false)

                // Act
                viewModel.onSeekStart(150_000)
                viewModel.onSeekRelease()

                // Assert
                coVerify(exactly = 0) { seekTo(any()) }
            }

        private fun whileObserved(body: suspend ReceiveTurbine<SeekBarUiState?>.(PlayerViewModel) -> Unit) =
            runTest(dispatcher) {
                every { observeNowPlaying() } returns engine
                val viewModel = playerViewModel()
                viewModel.seekBar.test {
                    body(viewModel)
                    cancelAndIgnoreRemainingEvents()
                }
            }
    }

    @Test
    fun `tells it when the system rejects an order`() =
        runTest(dispatcher) {
            // Arrange
            every { observeNowPlaying() } returns emptyFlow()
            every { observeRejectedOrders() } returns flowOf(Unit)
            val viewModel = playerViewModel()

            // Act + Assert
            viewModel.rejectedOrders.test {
                assertThat(awaitItem()).isEqualTo(Unit)
                awaitComplete()
            }
        }

    @Test
    fun `relays the notices about the tracks passed over when the engine tells them`() =
        runTest {
            // Arrange
            every { observeNowPlaying() } returns flowOf(NowPlayingState.IDLE)
            every { observeSkipNotices() } returns flowOf(SkipNotice.NothingPlayable)
            val viewModel = playerViewModel()

            // Act & Assert
            viewModel.skipNotices.test {
                assertThat(awaitItem()).isEqualTo(SkipNotice.NothingPlayable)
                awaitComplete()
            }
        }

    private fun playerViewModel() =
        PlayerViewModel(
            observeNowPlaying,
            observeRejectedOrders,
            observeSkipNotices,
            TransportUseCases(
                togglePlayPause,
                skipToNext,
                skipToPrevious,
                stopPlayback,
                cycleRepeatMode,
                toggleShuffle,
            ),
            seekTo,
        )
}
