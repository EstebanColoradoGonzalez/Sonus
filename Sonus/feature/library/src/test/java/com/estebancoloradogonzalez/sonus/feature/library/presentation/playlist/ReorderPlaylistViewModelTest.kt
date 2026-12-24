package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ReorderPlaylistUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryContent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.TrackViewBuilder
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReorderPlaylistViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val reorderPlaylist = mockk<ReorderPlaylistUseCase>()
    private val saved = OperationResult.Success(Unit)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { reorderPlaylist(any()) } returns saved
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The playlist with the tracks of those ids, in that order. */
    private fun playlistOf(vararg ids: Long) =
        LibraryContent.PlaylistTracks(
            PLAYLIST,
            ids.map { TrackViewBuilder().withId(it).build() },
            isPlaylistEmpty = ids.isEmpty(),
        )

    private fun viewModelShowing(playlist: LibraryContent.PlaylistTracks = playlistOf(A, B, C, D)) =
        ReorderPlaylistViewModel(reorderPlaylist).apply { onListShown(playlist) }

    /** Drags D to the beginning, without dropping it. */
    private fun ReorderPlaylistViewModel.dragLastToFirst() {
        onDragStart(D)
        onDragMove(0)
    }

    /** Saving waits for the result to be completed. */
    private fun slowSave(): CompletableDeferred<OperationResult<Unit>> =
        CompletableDeferred<OperationResult<Unit>>().also { result ->
            coEvery { reorderPlaylist(any()) } coAnswers { result.await() }
        }

    private fun test(body: suspend TestScope.() -> Unit) = runTest(dispatcher) { body() }

    @Test
    fun `saves the new order without a notice when the track is dropped in another place`() =
        test {
            // Arrange (QA-01)
            val vm = viewModelShowing()

            // Act
            vm.dragLastToFirst()
            vm.onDrop()
            runCurrent()

            // Assert
            coVerify(exactly = 1) { reorderPlaylist(PlaylistCommand.Reorder(PLAYLIST, listOf(D, A, B, C), D)) }
            vm.events.test { expectNoEvents() }
        }

    @Test
    fun `shows the new order until the list has it when the track is dropped`() =
        test {
            // Arrange (QA-01)
            val vm = viewModelShowing()
            vm.dragLastToFirst()

            // Act
            vm.onDrop()
            runCurrent()
            val whileWaiting = vm.drag.value
            vm.onListShown(playlistOf(D, A, B, C))
            runCurrent()

            // Assert
            assertThat(whileWaiting?.drag?.orderedIds).containsExactly(D, A, B, C).inOrder()
            assertThat(vm.drag.value).isNull()
        }

    @Test
    fun `saves nothing when the track is dropped in its place`() =
        test {
            // Arrange (QA-04)
            val vm = viewModelShowing()

            // Act
            vm.onDragStart(B)
            listOf(3, 1).forEach(vm::onDragMove)
            vm.onDrop()
            advanceUntilIdle()

            // Assert
            assertThat(vm.drag.value).isNull()
            coVerify(exactly = 0) { reorderPlaylist(any()) }
        }

    @Test
    fun `goes back to the previous order and tells it once when it cannot be saved`() =
        test {
            // Arrange (QA-07)
            coEvery { reorderPlaylist(any()) } returnsMany
                listOf(OperationResult.Failure(DomainError.StorageIo), saved)
            val vm = viewModelShowing()

            vm.events.test {
                // Act
                vm.dragLastToFirst()
                vm.onDrop()
                val event = awaitItem()
                runCurrent()
                val afterFailure = vm.drag.value
                vm.dragLastToFirst()
                vm.onDrop()
                advanceUntilIdle()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistNotReordered)
                assertThat(afterFailure).isNull()
                expectNoEvents()
                coVerify(exactly = 2) { reorderPlaylist(any()) }
            }
        }

    @Test
    fun `cancels the drag when the tracks change or the list can no longer be reordered`() =
        test {
            // Arrange (QA-08): B leaves, D leaves, all leave, X is back, and a text is written
            val changes =
                listOf(playlistOf(A, C, D), playlistOf(A, B, C), playlistOf(), playlistOf(A, X, B, C, D), null)
            val viewModels = changes.map { viewModelShowing() }

            // Act
            viewModels.zip(changes).forEach { (vm, change) ->
                vm.dragLastToFirst()
                vm.onListShown(change)
                vm.onDragMove(1)
                vm.onDrop()
            }
            advanceUntilIdle()

            // Assert
            assertThat(viewModels.mapNotNull { it.drag.value }).isEmpty()
            coVerify(exactly = 0) { reorderPlaylist(any()) }
        }

    @Test
    fun `tells nothing when a track left before the move was saved`() =
        test {
            // Arrange (QA-08)
            val result = slowSave()
            val vm = viewModelShowing()
            vm.dragLastToFirst()
            vm.onDrop()
            runCurrent()

            // Act
            vm.onListShown(playlistOf(A, C, D))
            result.complete(OperationResult.Failure(DomainError.ReorderMismatch))
            runCurrent()

            // Assert
            assertThat(vm.drag.value).isNull()
            vm.events.test { expectNoEvents() }
        }

    @Test
    fun `goes on with the drag when only the information of the tracks changes`() =
        test {
            // Arrange (QA-09)
            val vm = viewModelShowing()
            val edited =
                listOf(A, B, C, D).map {
                    TrackViewBuilder().withId(it).withAvailability(TrackAvailability.UNSUPPORTED).build()
                }

            // Act
            vm.dragLastToFirst()
            vm.onListShown(playlistOf(A, B, C, D).copy(items = edited))
            vm.onDrop()
            runCurrent()

            // Assert
            coVerify(exactly = 1) { reorderPlaylist(PlaylistCommand.Reorder(PLAYLIST, listOf(D, A, B, C), D)) }
        }

    @Test
    fun `keeps the dropped track when a text is written while it is saved`() =
        test {
            // Arrange (QA-09)
            val result = slowSave()
            val vm = viewModelShowing()
            vm.dragLastToFirst()
            vm.onDrop()
            runCurrent()

            // Act
            vm.onListShown(null)
            val whileSaving = vm.drag.value
            result.complete(saved)
            advanceUntilIdle()

            // Assert
            assertThat(whileSaving?.drag?.orderedIds).containsExactly(D, A, B, C).inOrder()
            assertThat(vm.drag.value).isNull()
            coVerify(exactly = 1) { reorderPlaylist(any()) }
        }

    @Test
    fun `leaves the track in its place and lets drag again when the drag is interrupted`() =
        test {
            // Arrange (QA-10)
            val vm = viewModelShowing()
            vm.dragLastToFirst()

            // Act
            vm.onDragCancel()
            vm.onDrop()
            advanceUntilIdle()
            vm.onDragStart(A)

            // Assert
            assertThat(vm.drag.value?.drag?.itemId).isEqualTo(A)
            coVerify(exactly = 0) { reorderPlaylist(any()) }
        }

    @Test
    fun `tells the new place when the track is moved with the screen reader`() =
        test {
            // Arrange (QA-11)
            val vm = viewModelShowing()

            vm.events.test {
                // Act
                vm.onMove(C, -1)
                val up = awaitItem()
                vm.onListShown(playlistOf(A, C, B, D))
                advanceUntilIdle()
                vm.onMove(A, 1)
                val down = awaitItem()

                // Assert
                assertThat(listOf(up, down).distinct()).containsExactly(LibraryUiEvent.TrackMoved(2, 4))
                coVerify(exactly = 1) { reorderPlaylist(PlaylistCommand.Reorder(PLAYLIST, listOf(A, C, B, D), C)) }
                coVerify(exactly = 1) { reorderPlaylist(PlaylistCommand.Reorder(PLAYLIST, listOf(C, A, B, D), A)) }
            }
        }

    @Test
    fun `tells only the failure when the move of the screen reader cannot be saved`() =
        test {
            // Arrange (QA-11)
            coEvery { reorderPlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
            val vm = viewModelShowing()

            vm.events.test {
                // Act
                vm.onMove(C, -1)
                val event = awaitItem()
                advanceUntilIdle()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistNotReordered)
                expectNoEvents()
            }
        }

    @Test
    fun `moves nothing when the first track is moved up or the last one down`() =
        test {
            // Arrange (QA-11)
            val vm = viewModelShowing()

            // Act
            vm.onMove(A, -1)
            vm.onMove(D, 1)
            advanceUntilIdle()

            // Assert
            assertThat(vm.drag.value).isNull()
            coVerify(exactly = 0) { reorderPlaylist(any()) }
        }

    @Test
    fun `ignores another drag when one is in progress or being saved`() =
        test {
            // Arrange (QA-16)
            val result = slowSave()
            val vm = viewModelShowing()

            // Act
            vm.dragLastToFirst()
            vm.onDragStart(A)
            val whileDragging = vm.drag.value?.drag?.itemId
            vm.onDrop()
            vm.onDragStart(A)
            vm.onDragMove(3)
            vm.onDrop()
            runCurrent()
            val whileSaving = vm.drag.value?.drag?.itemId
            result.complete(saved)
            vm.onListShown(playlistOf(D, A, B, C))
            advanceUntilIdle()
            vm.onDragStart(A)

            // Assert
            assertThat(listOf(whileDragging, whileSaving)).containsExactly(D, D)
            assertThat(vm.drag.value?.drag?.itemId).isEqualTo(A)
            coVerify(exactly = 1) { reorderPlaylist(any()) }
        }

    @Test
    fun `ignores the second move of the screen reader when the first one is being saved`() =
        test {
            // Arrange (QA-16)
            val result = slowSave()
            val vm = viewModelShowing()

            // Act
            repeat(2) { vm.onMove(D, -1) }
            runCurrent()
            result.complete(saved)
            vm.onListShown(playlistOf(A, B, D, C))
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 1) { reorderPlaylist(any()) }
            coVerify(exactly = 1) { reorderPlaylist(PlaylistCommand.Reorder(PLAYLIST, listOf(A, B, D, C), D)) }
        }

    @Test
    fun `saves once and keeps the notice for later when the library is left after dropping`() =
        test {
            // Arrange (QA-18)
            val result = slowSave()
            val vm = viewModelShowing()
            vm.dragLastToFirst()
            vm.onDrop()
            runCurrent()

            // Act
            vm.onDragCancel()
            vm.onListShown(null)
            result.complete(OperationResult.Failure(DomainError.StorageIo))
            advanceUntilIdle()

            // Assert
            vm.events.test {
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.PlaylistNotReordered)
                expectNoEvents()
            }
            coVerify(exactly = 1) { reorderPlaylist(any()) }
        }

    private companion object {
        const val PLAYLIST = 50L
        const val A = 40L
        const val B = 41L
        const val C = 42L
        const val D = 43L
        const val X = 49L
    }
}
