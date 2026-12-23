package com.estebancoloradogonzalez.sonus.feature.player.presentation

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveQueueUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RemoveFromQueueUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueueViewModelTest {
    private val queue = MutableSharedFlow<List<QueueTrackView>>(replay = 1)
    private val nowPlaying = MutableStateFlow(playing(currentQueueItemId = 3))
    private val removeFromQueue = mockk<RemoveFromQueueUseCase>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { removeFromQueue(any()) } returns OperationResult.Success(Unit)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun playing(currentQueueItemId: Long?) =
        NowPlayingState.IDLE.copy(status = PlaybackStatus.PLAYING, currentQueueItemId = currentQueueItemId)

    private fun tracks(vararg ids: Long) = ids.map { QueueTrackView(it, "T$it", "", TrackAvailability.AVAILABLE) }

    private fun TestScope.observedViewModel(): QueueViewModel {
        val observeQueue = mockk<ObserveQueueUseCase> { every { this@mockk() } returns queue }
        val observeNowPlaying = mockk<ObserveNowPlayingUseCase> { every { this@mockk() } returns nowPlaying }
        val viewModel = QueueViewModel(observeQueue, observeNowPlaying, removeFromQueue)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `shows nothing when the queue has not been read yet`() =
        runTest {
            // Arrange
            val viewModel = observedViewModel()

            // Act
            val tracks = viewModel.uiState.value.tracks

            // Assert
            assertThat(tracks).isNull()
        }

    @Test
    fun `shows the queue with its current track when both are known`() =
        runTest {
            // Arrange
            val viewModel = observedViewModel()

            // Act
            queue.emit(tracks(1, 2, 3, 4, 5))
            runCurrent()

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks(1, 2, 3, 4, 5), currentQueueItemId = 3))
            assertThat(viewModel.uiState.value.currentIndex).isEqualTo(2)
        }

    @Test
    fun `shows the new queue and current track when they change`() =
        runTest {
            // Arrange
            val viewModel = observedViewModel()
            queue.emit(tracks(1, 2, 3))
            runCurrent()

            // Act
            queue.emit(tracks(3, 1))
            nowPlaying.value = playing(currentQueueItemId = 1)
            runCurrent()

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks(3, 1), currentQueueItemId = 1))
        }

    @Test
    fun `shows an empty queue when there is no session even if one is saved`() =
        runTest {
            // Arrange
            nowPlaying.value = NowPlayingState.IDLE
            val viewModel = observedViewModel()

            // Act
            queue.emit(tracks(1, 2))
            runCurrent()

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks = emptyList()))
        }

    @Test
    fun `removes one track and tells it once when tapped twice within the window`() =
        runTest {
            // Arrange
            val viewModel = observedViewModel()

            // Act
            viewModel.onRemove(3)
            advanceTimeBy(299)
            viewModel.onRemove(4)
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 1) { removeFromQueue(any()) }
            coVerify { removeFromQueue(PlayerCommand.RemoveFromQueue(3)) }
            viewModel.events.test {
                assertThat(awaitItem()).isEqualTo(QueueUiEvent.TrackRemoved)
                expectNoEvents()
            }
        }

    @Test
    fun `removes both tracks when the taps are further apart`() =
        runTest {
            // Arrange
            val viewModel = observedViewModel()

            // Act
            viewModel.onRemove(4)
            advanceTimeBy(301)
            viewModel.onRemove(5)
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 1) { removeFromQueue(PlayerCommand.RemoveFromQueue(4)) }
            coVerify(exactly = 1) { removeFromQueue(PlayerCommand.RemoveFromQueue(5)) }
        }

    @Test
    fun `tells nothing when the track had already left the queue`() =
        runTest {
            // Arrange
            coEvery { removeFromQueue(any()) } returns
                OperationResult.Failure(DomainError.EntityNotFound("queue_item", 3))
            val viewModel = observedViewModel()

            // Act
            viewModel.onRemove(3)
            advanceUntilIdle()

            // Assert
            viewModel.events.test { expectNoEvents() }
        }
}
