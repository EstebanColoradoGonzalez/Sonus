package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DeletePlaylistUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.PlaylistViewBuilder
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeletePlaylistViewModelTest {
    private val deletePlaylist = mockk<DeletePlaylistUseCase>()
    private val running = PlaylistViewBuilder().withId(1).withName("Para correr").build()
    private val trips = PlaylistViewBuilder().withId(2).withName("Viajes").build()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        deletingGives(OperationResult.Success(Unit))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun deletingGives(result: OperationResult<Unit>) {
        coEvery { deletePlaylist(any()) } returns result
    }

    /** Deleting a playlist lasts until the result is completed. */
    private fun slowDeleting(): CompletableDeferred<OperationResult<Unit>> {
        val result = CompletableDeferred<OperationResult<Unit>>()
        coEvery { deletePlaylist(any()) } coAnswers { result.await() }
        return result
    }

    /** The dialog of [running] open. */
    private fun confirming() =
        DeletePlaylistViewModel(deletePlaylist).apply { onCommand(DeletePlaylistCommand.Open(running)) }

    @Test
    fun `shows the playlist and deletes nothing when it opens`() {
        // Arrange (QA-02)
        val vm = DeletePlaylistViewModel(deletePlaylist)

        // Act
        vm.onCommand(DeletePlaylistCommand.Open(running))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState(playlist = running))
        coVerify(exactly = 0) { deletePlaylist(any()) }
    }

    @Test
    fun `closes without a notice and deletes nothing when it is cancelled`() =
        runTest {
            // Arrange (QA-03)
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeletePlaylistCommand.Cancel)

                // Assert
                assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState())
                expectNoEvents()
                coVerify(exactly = 0) { deletePlaylist(any()) }
            }
        }

    @Test
    fun `closes and tells it when the playlist is deleted`() =
        runTest {
            // Arrange (QA-01)
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeletePlaylistCommand.Delete)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistDeleted)
                assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState())
                coVerify(exactly = 1) { deletePlaylist(PlaylistCommand.Delete(running.id)) }
            }
        }

    @Test
    fun `stays open with the message and without a notice when it cannot be deleted`() =
        runTest {
            // Arrange (QA-08, QA-13)
            deletingGives(OperationResult.Failure(DomainError.StorageIo))
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeletePlaylistCommand.Delete)

                // Assert
                assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState(playlist = running, hasFailed = true))
                expectNoEvents()
            }
        }

    @Test
    fun `opens without the message when it failed and was cancelled before`() {
        // Arrange (QA-08)
        deletingGives(OperationResult.Failure(DomainError.StorageIo))
        val vm = confirming()
        vm.onCommand(DeletePlaylistCommand.Delete)

        // Act
        vm.onCommand(DeletePlaylistCommand.Cancel)
        vm.onCommand(DeletePlaylistCommand.Open(running))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState(playlist = running))
    }

    @Test
    fun `removes the message and deletes it when it is asked for again after failing`() =
        runTest {
            // Arrange (QA-08)
            deletingGives(OperationResult.Failure(DomainError.StorageIo))
            val vm = confirming()
            vm.onCommand(DeletePlaylistCommand.Delete)
            val result = slowDeleting()

            vm.events.test {
                // Act
                vm.onCommand(DeletePlaylistCommand.Delete)
                val whileDeleting = vm.uiState.value
                result.complete(OperationResult.Success(Unit))
                val event = awaitItem()

                // Assert
                assertThat(whileDeleting).isEqualTo(DeletePlaylistUiState(playlist = running, isDeleting = true))
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistDeleted)
                assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState())
            }
        }

    @Test
    fun `deletes once and tells it once when it is asked for many times in a row`() =
        runTest {
            // Arrange (QA-10, QA-13)
            val result = slowDeleting()
            val vm = confirming()

            vm.events.test {
                // Act
                repeat(3) { vm.onCommand(DeletePlaylistCommand.Delete) }
                result.complete(OperationResult.Success(Unit))
                vm.onCommand(DeletePlaylistCommand.Delete)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistDeleted)
                expectNoEvents()
                coVerify(exactly = 1) { deletePlaylist(any()) }
            }
        }

    @Test
    fun `stays open and ignores every order when it is deleting`() {
        // Arrange (QA-10)
        slowDeleting()
        val vm = confirming()
        vm.onCommand(DeletePlaylistCommand.Delete)

        // Act
        vm.onCommand(DeletePlaylistCommand.Cancel)
        vm.onCommand(DeletePlaylistCommand.Open(trips))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState(playlist = running, isDeleting = true))
    }

    @Test
    fun `closes without a notice or an error when the playlist no longer exists`() =
        runTest {
            // Arrange (QA-11)
            deletingGives(OperationResult.Failure(DomainError.EntityNotFound("playlist", running.id)))
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeletePlaylistCommand.Delete)

                // Assert
                assertThat(vm.uiState.value).isEqualTo(DeletePlaylistUiState())
                expectNoEvents()
            }
        }
}
