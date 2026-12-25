package com.estebancoloradogonzalez.sonus.feature.library.presentation.delete

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.LibraryCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CountPlaylistsWithTrackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DeleteFileUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.GetTrackFileNameUseCase
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.TrackViewBuilder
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
class DeleteFileViewModelTest {
    private val deleteFile = mockk<DeleteFileUseCase>()
    private val countPlaylists = mockk<CountPlaylistsWithTrackUseCase>()
    private val getFileName = mockk<GetTrackFileNameUseCase>()
    private val intro = TrackViewBuilder().withId(1).build()
    private val other = TrackViewBuilder().withId(2).build()

    /** The dialog of [intro] as it opens. */
    private val open = DeleteFileUiState(track = intro, playlistCount = 3, fileName = "01 - Intro.mp3")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { countPlaylists(any()) } returns OperationResult.Success(3)
        coEvery { getFileName(any()) } returns OperationResult.Success("01 - Intro.mp3")
        deletingGives(OperationResult.Success(Unit))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun deletingGives(result: OperationResult<Unit>) {
        coEvery { deleteFile(any()) } returns result
    }

    /** Deleting a file lasts until the result is completed. */
    private fun slowDeleting(): CompletableDeferred<OperationResult<Unit>> {
        val result = CompletableDeferred<OperationResult<Unit>>()
        coEvery { deleteFile(any()) } coAnswers { result.await() }
        return result
    }

    private fun viewModel() = DeleteFileViewModel(deleteFile, countPlaylists, getFileName)

    private fun confirming() = viewModel().apply { onCommand(DeleteFileCommand.Open(intro)) }

    @Test
    fun `shows the file and its playlists and deletes nothing when it opens`() {
        // Arrange (QA-02)
        val vm = viewModel()

        // Act
        vm.onCommand(DeleteFileCommand.Open(intro))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(open)
        coVerify(exactly = 0) { deleteFile(any()) }
    }

    @Test
    fun `opens without the name of the file when it is slow or cannot be read`() {
        // Arrange (QA-02)
        val name = CompletableDeferred<OperationResult<String?>>()
        coEvery { getFileName(any()) } coAnswers { name.await() }
        val vm = viewModel()

        // Act
        vm.onCommand(DeleteFileCommand.Open(intro))
        val whileReading = vm.uiState.value
        name.complete(OperationResult.Failure(DomainError.StorageIo))

        // Assert
        assertThat(listOf(whileReading, vm.uiState.value).distinct()).containsExactly(open.copy(fileName = null))
    }

    @Test
    fun `stays closed when it is cancelled before the name of the file is read`() {
        // Arrange (QA-03)
        val name = CompletableDeferred<OperationResult<String?>>()
        coEvery { getFileName(any()) } coAnswers { name.await() }
        val vm = confirming()

        // Act
        vm.onCommand(DeleteFileCommand.Cancel)
        name.complete(OperationResult.Success("01 - Intro.mp3"))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(DeleteFileUiState())
    }

    @Test
    fun `tells it and stays closed when its playlists cannot be read`() =
        runTest {
            // Arrange
            coEvery { countPlaylists(any()) } returns OperationResult.Failure(DomainError.StorageIo)
            val vm = viewModel()

            vm.events.test {
                // Act
                vm.onCommand(DeleteFileCommand.Open(intro))
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.FileNotDeleted)
                assertThat(vm.uiState.value).isEqualTo(DeleteFileUiState())
            }
        }

    @Test
    fun `closes without a notice and deletes nothing when it is cancelled`() =
        runTest {
            // Arrange (QA-03)
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeleteFileCommand.Cancel)

                // Assert
                assertThat(vm.uiState.value).isEqualTo(DeleteFileUiState())
                expectNoEvents()
                coVerify(exactly = 0) { deleteFile(any()) }
            }
        }

    @Test
    fun `closes and tells it when the file is deleted`() =
        runTest {
            // Arrange (QA-01)
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeleteFileCommand.Delete)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.FileDeleted)
                assertThat(vm.uiState.value).isEqualTo(DeleteFileUiState())
                coVerify(exactly = 1) { deleteFile(LibraryCommand.DeleteFile(intro.id, confirmed = true)) }
            }
        }

    @Test
    fun `closes and tells that the track is gone when there was nothing to delete`() =
        runTest {
            // Arrange (QA-10, QA-17)
            val errors = listOf(DomainError.FileUnavailable, DomainError.EntityNotFound("track", intro.id))
            val vm = viewModel()

            vm.events.test {
                // Act
                val events =
                    errors.map { error ->
                        deletingGives(OperationResult.Failure(error))
                        vm.onCommand(DeleteFileCommand.Open(intro))
                        vm.onCommand(DeleteFileCommand.Delete)
                        awaitItem()
                    }

                // Assert
                assertThat(events.distinct()).containsExactly(LibraryUiEvent.TrackMissing)
                assertThat(vm.uiState.value).isEqualTo(DeleteFileUiState())
            }
        }

    @Test
    fun `stays open with the reason and without a notice when it cannot be deleted`() =
        runTest {
            // Arrange (QA-11, QA-13, QA-21)
            deletingGives(OperationResult.Failure(DomainError.PermissionRevoked))
            val vm = confirming()

            vm.events.test {
                // Act
                vm.onCommand(DeleteFileCommand.Delete)

                // Assert
                assertThat(vm.uiState.value).isEqualTo(open.copy(error = DomainError.PermissionRevoked))
                expectNoEvents()
            }
        }

    @Test
    fun `tells each reason with its own message when it cannot be deleted`() {
        // Arrange (QA-11, QA-13)
        val errors =
            listOf(
                DomainError.PermissionRevoked,
                DomainError.ScanInProgress,
                DomainError.StorageIo,
                DomainError.CatalogNotUpdated,
            )

        // Act
        val messages = errors.map { it.messageRes() }

        // Assert
        assertThat(messages)
            .containsExactly(
                R.string.delete_file_error_permission,
                R.string.delete_file_error_busy,
                R.string.delete_file_error,
                R.string.delete_file_error_library,
            ).inOrder()
    }

    @Test
    fun `removes the message and deletes it when it is asked for again after failing`() =
        runTest {
            // Arrange (QA-11)
            deletingGives(OperationResult.Failure(DomainError.StorageIo))
            val vm = confirming()
            vm.onCommand(DeleteFileCommand.Delete)
            val result = slowDeleting()

            vm.events.test {
                // Act
                vm.onCommand(DeleteFileCommand.Delete)
                val whileDeleting = vm.uiState.value
                result.complete(OperationResult.Success(Unit))
                val event = awaitItem()

                // Assert
                assertThat(whileDeleting).isEqualTo(open.copy(isDeleting = true))
                assertThat(event).isEqualTo(LibraryUiEvent.FileDeleted)
            }
        }

    @Test
    fun `deletes once and tells it once when it is asked for many times in a row`() =
        runTest {
            // Arrange (QA-16, QA-21)
            val result = slowDeleting()
            val vm = confirming()

            vm.events.test {
                // Act
                repeat(3) { vm.onCommand(DeleteFileCommand.Delete) }
                result.complete(OperationResult.Success(Unit))
                vm.onCommand(DeleteFileCommand.Delete)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.FileDeleted)
                expectNoEvents()
                coVerify(exactly = 1) { deleteFile(any()) }
            }
        }

    @Test
    fun `stays open and ignores every order when it is deleting`() {
        // Arrange (QA-16)
        slowDeleting()
        val vm = confirming()
        vm.onCommand(DeleteFileCommand.Delete)

        // Act
        vm.onCommand(DeleteFileCommand.Cancel)
        vm.onCommand(DeleteFileCommand.Open(other))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(open.copy(isDeleting = true))
    }
}
