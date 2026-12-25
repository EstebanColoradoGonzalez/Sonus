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
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ReorderQueueUseCase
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
    private val reorderQueue = mockk<ReorderQueueUseCase>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { removeFromQueue(any()) } returns OperationResult.Success(Unit)
        // The saved queue changes a bit before the order is answered.
        coEvery { reorderQueue(any()) } coAnswers {
            val command = firstArg<PlayerCommand.ReorderQueue>()
            queue.emit(tracks(*command.orderedQueueItemIds.toLongArray()))
            OperationResult.Success(Unit)
        }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun playing(currentQueueItemId: Long?) =
        NowPlayingState.IDLE.copy(status = PlaybackStatus.PLAYING, currentQueueItemId = currentQueueItemId)

    private fun tracks(vararg ids: Long) =
        ids.map { id ->
            QueueTrackView(
                queueItemId = id,
                title = "T$id",
                artistName = "",
                availability = TrackAvailability.AVAILABLE,
                uri = "content://track/$id",
                hasEmbeddedArtwork = false,
                fileLastModifiedMs = 1,
            )
        }

    private fun TestScope.observedViewModel(): QueueViewModel {
        val observeQueue = mockk<ObserveQueueUseCase> { every { this@mockk() } returns queue }
        val observeNowPlaying = mockk<ObserveNowPlayingUseCase> { every { this@mockk() } returns nowPlaying }
        val viewModel = QueueViewModel(observeQueue, observeNowPlaying, removeFromQueue, reorderQueue)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    /** The queue 1 to 5, with 2 as its current track and 4 picked up. */
    private suspend fun TestScope.draggingViewModel(): QueueViewModel {
        nowPlaying.value = playing(currentQueueItemId = 2)
        queue.emit(tracks(1, 2, 3, 4, 5))
        val viewModel = observedViewModel()
        viewModel.onDragStart(4)
        runCurrent()
        return viewModel
    }

    private val QueueViewModel.shownIds: List<Long>
        get() = uiState.value.tracks.orEmpty().map { it.queueItemId }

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
    fun `shows nothing yet when the session is being restored`() =
        runTest {
            // Arrange
            nowPlaying.value = NowPlayingState.IDLE.copy(isRestoring = true)
            val viewModel = observedViewModel()

            // Act
            queue.emit(tracks(1, 2))
            runCurrent()

            // Assert
            assertThat(viewModel.uiState.value.tracks).isNull()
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

    @Test
    fun `shows where the track would be left without requesting anything when it is dragged`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()

            // Act
            viewModel.onDragMove(place = 0)
            runCurrent()

            // Assert
            assertThat(viewModel.uiState.value)
                .isEqualTo(QueueUiState(tracks(4, 1, 2, 3, 5), currentQueueItemId = 2, draggedQueueItemId = 4))
            coVerify(exactly = 0) { reorderQueue(any()) }
        }

    @Test
    fun `requests a single move when the track is dropped after several places`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()
            listOf(2, 1, 0).forEach(viewModel::onDragMove)

            // Act
            viewModel.onDrop()
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 1) { reorderQueue(any()) }
            coVerify { reorderQueue(PlayerCommand.ReorderQueue(listOf(4, 1, 2, 3, 5), movedQueueItemId = 4)) }
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks(4, 1, 2, 3, 5), currentQueueItemId = 2))
            viewModel.events.test { expectNoEvents() }
        }

    @Test
    fun `keeps showing the new order when the saved queue has not arrived yet`() =
        runTest {
            // Arrange
            coEvery { reorderQueue(any()) } returns OperationResult.Success(Unit)
            val viewModel = draggingViewModel()
            viewModel.onDragMove(place = 0)

            // Act
            viewModel.onDrop()
            advanceTimeBy(100)

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks(4, 1, 2, 3, 5), currentQueueItemId = 2))
        }

    @Test
    fun `requests nothing when the track is dropped where it started`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()
            listOf(0, 3).forEach(viewModel::onDragMove)

            // Act
            viewModel.onDrop()
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 0) { reorderQueue(any()) }
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks(1, 2, 3, 4, 5), currentQueueItemId = 2))
        }

    @Test
    fun `goes on dragging when the current track changes`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()
            viewModel.onDragMove(place = 0)

            // Act
            nowPlaying.value = playing(currentQueueItemId = 3)
            runCurrent()

            // Assert
            assertThat(viewModel.uiState.value)
                .isEqualTo(QueueUiState(tracks(4, 1, 2, 3, 5), currentQueueItemId = 3, draggedQueueItemId = 4))
        }

    @Test
    fun `cancels the drag and requests nothing when the queue changes`() =
        runTest {
            // Arrange
            val changes = listOf(longArrayOf(1, 2, 3, 4), longArrayOf(1, 2, 3, 5), longArrayOf(2, 5, 1, 4, 3))
            val viewModels =
                changes.map { change ->
                    val viewModel = draggingViewModel()
                    viewModel.onDragMove(place = 0)
                    queue.emit(tracks(*change))
                    runCurrent()
                    viewModel to viewModel.uiState.value
                }

            // Act
            viewModels.forEach { (viewModel, _) ->
                viewModel.onDragMove(place = 1)
                viewModel.onDrop()
            }
            advanceUntilIdle()

            // Assert
            assertThat(viewModels.map { (_, state) -> state })
                .isEqualTo(changes.map { QueueUiState(tracks(*it), currentQueueItemId = 2) })
            coVerify(exactly = 0) { reorderQueue(any()) }
        }

    @Test
    fun `shows an empty queue when the session is closed while dragging`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()

            // Act
            nowPlaying.value = NowPlayingState.IDLE
            runCurrent()
            viewModel.onDrop()
            advanceUntilIdle()

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks = emptyList()))
            coVerify(exactly = 0) { reorderQueue(any()) }
        }

    @Test
    fun `puts the track back when the drag is interrupted`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()
            viewModel.onDragMove(place = 0)

            // Act
            viewModel.onDragCancel()
            viewModel.onDrop()
            advanceUntilIdle()

            // Assert
            assertThat(viewModel.uiState.value).isEqualTo(QueueUiState(tracks(1, 2, 3, 4, 5), currentQueueItemId = 2))
            coVerify(exactly = 0) { reorderQueue(any()) }
        }

    @Test
    fun `ignores the other controls when a track is being dragged`() =
        runTest {
            // Arrange
            val viewModel = draggingViewModel()

            // Act
            viewModel.onRemove(1)
            viewModel.onDragStart(2)
            viewModel.onDragMove(place = 4)
            viewModel.onDrop()
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 0) { removeFromQueue(any()) }
            assertThat(viewModel.shownIds).containsExactly(1L, 2L, 3L, 5L, 4L).inOrder()
        }

    @Test
    fun `shows the current queue without telling anything when the move is rejected`() =
        runTest {
            // Arrange
            coEvery { reorderQueue(any()) } returns OperationResult.Failure(DomainError.ReorderMismatch)
            val viewModel = draggingViewModel()
            viewModel.onDragMove(place = 0)

            // Act
            viewModel.onDrop()
            advanceUntilIdle()

            // Assert
            assertThat(viewModel.shownIds).containsExactly(1L, 2L, 3L, 4L, 5L).inOrder()
            viewModel.events.test { expectNoEvents() }
        }

    @Test
    fun `moves the track one place and tells where when it is moved by an action`() =
        runTest {
            // Arrange
            queue.emit(tracks(1, 2, 3, 4, 5))
            val viewModel = observedViewModel()

            // Act
            viewModel.onMove(3, step = -1)
            advanceUntilIdle()

            // Assert
            assertThat(viewModel.shownIds).containsExactly(1L, 3L, 2L, 4L, 5L).inOrder()
            viewModel.events.test {
                assertThat(awaitItem()).isEqualTo(QueueUiEvent.TrackMoved(place = 2, total = 5))
                expectNoEvents()
            }
        }

    @Test
    fun `moves the track two places when the action is chosen twice in a row`() =
        runTest {
            // Arrange
            queue.emit(tracks(1, 3, 2, 4, 5))
            val viewModel = observedViewModel()

            // Act
            repeat(2) { viewModel.onMove(3, step = 1) }
            advanceUntilIdle()

            // Assert
            assertThat(viewModel.shownIds).containsExactly(1L, 2L, 4L, 3L, 5L).inOrder()
            viewModel.events.test {
                assertThat(awaitItem()).isEqualTo(QueueUiEvent.TrackMoved(place = 3, total = 5))
                assertThat(awaitItem()).isEqualTo(QueueUiEvent.TrackMoved(place = 4, total = 5))
            }
        }

    @Test
    fun `requests nothing when an action would take the track out of the list`() =
        runTest {
            // Arrange
            queue.emit(tracks(1, 2))
            val viewModel = observedViewModel()

            // Act
            viewModel.onMove(1, step = -1)
            viewModel.onMove(2, step = 1)
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 0) { reorderQueue(any()) }
        }
}
