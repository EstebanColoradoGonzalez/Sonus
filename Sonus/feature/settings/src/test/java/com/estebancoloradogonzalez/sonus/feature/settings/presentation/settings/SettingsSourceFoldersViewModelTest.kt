package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.LibraryUpdateState
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolderRemovalImpact
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.AddSourceFolderUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DetectSourceFolderOverlapUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.GetSourceFolderRemovalImpactUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveSourceFoldersUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RemoveSourceFolderUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RescanLibraryUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.UpdateLibraryWithFolderUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsSourceFoldersViewModelTest {
    private val observeSourceFolders = mockk<ObserveSourceFoldersUseCase>()
    private val detectSourceFolderOverlap = mockk<DetectSourceFolderOverlapUseCase>()
    private val addSourceFolder = mockk<AddSourceFolderUseCase>()
    private val getRemovalImpact = mockk<GetSourceFolderRemovalImpactUseCase>()
    private val removeSourceFolder = mockk<RemoveSourceFolderUseCase>()
    private val rescanLibrary = mockk<RescanLibraryUseCase>(relaxed = true)
    private val updateWithFolder = mockk<UpdateLibraryWithFolderUseCase>(relaxed = true)
    private val updates = MutableStateFlow(LibraryUpdateState())

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(folders: List<SourceFolder> = emptyList()): SettingsSourceFoldersViewModel {
        every { observeSourceFolders() } returns flowOf(folders)
        return SettingsSourceFoldersViewModel(
            observeSourceFolders,
            detectSourceFolderOverlap,
            addSourceFolder,
            getRemovalImpact,
            removeSourceFolder,
            LibraryUpdateUseCases(
                observe = mockk { every { this@mockk() } returns updates },
                withFolder = updateWithFolder,
                rescan = rescanLibrary,
            ),
        )
    }

    private fun folder(id: Long = 1L) =
        SourceFolder(id = id, treeUri = "content://tree/$id", displayPath = "Folder $id", dateAddedMs = id)

    private fun impactOf(trackCount: Int) = SourceFolderRemovalImpact(trackCount, playlistCount = 2)

    @Test
    fun `reflects the registered folders on observe`() {
        // Arrange + Act (AC1/AC2)
        val vm = viewModel(listOf(folder(1L), folder(2L)))

        // Assert
        assertThat(vm.uiState.value.folders).hasSize(2)
        assertThat(vm.uiState.value.isUpdating).isFalse()
    }

    @Test
    fun `emits LaunchFolderPicker on AddFolderClicked`() =
        runTest {
            val vm = viewModel()

            vm.events.test {
                vm.onCommand(SettingsSourceFoldersCommand.AddFolderClicked)
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.LaunchFolderPicker)
            }
        }

    @Test
    fun `notifies added and brings its tracks in when the folder is registered without overlap`() =
        runTest {
            // Arrange - AC1/AC6 — success path, no overlap
            coEvery { detectSourceFolderOverlap(any()) } returns false
            coEvery { addSourceFolder(any()) } returns OperationResult.Success(1L)
            val vm = viewModel()

            vm.events.test {
                // Act
                vm.onCommand(SettingsSourceFoldersCommand.FolderPicked("content://tree/1"))

                // Assert
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyFolderAdded)
            }
            verify(exactly = 1) { updateWithFolder(1L) }
        }

    @Test
    fun `notifies overlap and brings its tracks in when the registered folder overlaps another`() =
        runTest {
            // Arrange - AC4 — registered but overlapping
            coEvery { detectSourceFolderOverlap(any()) } returns true
            coEvery { addSourceFolder(any()) } returns OperationResult.Success(2L)
            val vm = viewModel()

            vm.events.test {
                // Act
                vm.onCommand(SettingsSourceFoldersCommand.FolderPicked("content://tree/2"))

                // Assert
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyOverlap)
            }
            verify(exactly = 1) { updateWithFolder(2L) }
        }

    @Test
    fun `notifies duplicate without updating the library when the folder is a duplicate`() =
        runTest {
            // Arrange - AC3
            coEvery { detectSourceFolderOverlap(any()) } returns false
            coEvery { addSourceFolder(any()) } returns OperationResult.Failure(DomainError.DuplicateSourceFolder)
            val vm = viewModel()

            vm.events.test {
                // Act
                vm.onCommand(SettingsSourceFoldersCommand.FolderPicked("content://tree/1"))

                // Assert
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyDuplicate)
            }
            verify(exactly = 0) { updateWithFolder(any()) }
        }

    @Test
    fun `notifies permission denied when the OS denies the permission`() =
        runTest {
            // Arrange - AC5 — permission denied
            coEvery { detectSourceFolderOverlap(any()) } returns false
            coEvery { addSourceFolder(any()) } returns OperationResult.Failure(DomainError.PermissionDenied)
            val vm = viewModel()

            vm.events.test {
                // Act
                vm.onCommand(SettingsSourceFoldersCommand.FolderPicked("content://tree/1"))

                // Assert
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyPermissionDenied)
            }
            verify(exactly = 0) { updateWithFolder(any()) }
        }

    @Test
    fun `notifies selection cancelled on SelectionCancelled`() =
        runTest {
            // AC5 — cancellation
            val vm = viewModel()

            vm.events.test {
                vm.onCommand(SettingsSourceFoldersCommand.SelectionCancelled)
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifySelectionCancelled)
            }
        }

    @Test
    fun `raises the removal dialog with impact and not-last flag on RemoveFolderClicked`() =
        runTest {
            // US-006 AC1 — two folders, impact reported, not the last one
            coEvery { getRemovalImpact(1L) } returns impactOf(trackCount = 7)
            val vm = viewModel(listOf(folder(1L), folder(2L)))

            vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderClicked(1L, "Folder 1"))

            val pending = vm.uiState.value.pendingRemoval
            assertThat(pending).isNotNull()
            assertThat(pending!!.trackCount).isEqualTo(7)
            assertThat(pending.playlistCount).isEqualTo(2)
            assertThat(pending.isLastFolder).isFalse()
        }

    @Test
    fun `flags the removal dialog as last folder when only one remains`() =
        runTest {
            // US-006 AC8 — removing the only folder empties the library
            coEvery { getRemovalImpact(1L) } returns impactOf(trackCount = 3)
            val vm = viewModel(listOf(folder(1L)))

            vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderClicked(1L, "Folder 1"))

            assertThat(vm.uiState.value.pendingRemoval?.isLastFolder).isTrue()
        }

    @Test
    fun `removes and notifies clearing the dialog on RemoveFolderConfirmed`() =
        runTest {
            // US-006 AC1/AC2 — confirmed removal
            coEvery { getRemovalImpact(1L) } returns impactOf(trackCount = 2)
            coEvery { removeSourceFolder(any()) } returns OperationResult.Success(Unit)
            val vm = viewModel(listOf(folder(1L), folder(2L)))
            vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderClicked(1L, "Folder 1"))

            vm.events.test {
                vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderConfirmed)
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyFolderRemoved)
            }
            assertThat(vm.uiState.value.pendingRemoval).isNull()
        }

    @Test
    fun `notifies failure when the folder is gone on RemoveFolderConfirmed`() =
        runTest {
            // US-006 AC9 — ERR_ENTITY_NOT_FOUND
            coEvery { getRemovalImpact(1L) } returns impactOf(trackCount = 0)
            coEvery { removeSourceFolder(any()) } returns
                OperationResult.Failure(DomainError.EntityNotFound("SourceFolder", 1L))
            val vm = viewModel(listOf(folder(1L)))
            vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderClicked(1L, "Folder 1"))

            vm.events.test {
                vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderConfirmed)
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyRemoveFailed)
            }
            assertThat(vm.uiState.value.pendingRemoval).isNull()
        }

    @Test
    fun `dismisses the removal dialog without effect on RemoveFolderDismissed`() =
        runTest {
            // US-006 AC6 — cancellation leaves everything intact
            coEvery { getRemovalImpact(1L) } returns impactOf(trackCount = 5)
            val vm = viewModel(listOf(folder(1L)))
            vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderClicked(1L, "Folder 1"))

            vm.onCommand(SettingsSourceFoldersCommand.RemoveFolderDismissed)

            assertThat(vm.uiState.value.pendingRemoval).isNull()
        }

    @Test
    fun `enqueues an incremental rescan when there are folders on RescanClicked`() =
        runTest {
            // Arrange - US-007 AC1 — manual re-scan with at least one folder configured
            val vm = viewModel(listOf(folder(1L)))

            vm.events.test {
                // Act
                vm.onCommand(SettingsSourceFoldersCommand.RescanClicked)

                // Assert
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyRescanStarted)
            }
            coVerify(exactly = 1) { rescanLibrary(ScanMode.INCREMENTAL) }
        }

    @Test
    fun `notifies no folders without starting a scan when there are none on RescanClicked`() =
        runTest {
            // Arrange - US-007 — the scan needs at least one source folder (US-005 precondition)
            val vm = viewModel(emptyList())

            vm.events.test {
                // Act
                vm.onCommand(SettingsSourceFoldersCommand.RescanClicked)

                // Assert
                assertThat(awaitItem()).isEqualTo(SettingsSourceFoldersEvent.NotifyNoFoldersToScan)
            }
            coVerify(exactly = 0) { rescanLibrary(any()) }
        }

    @Test
    fun `tells that the library is being updated only when the tracks of a new folder are arriving`() {
        // Arrange (US-044 Scenario 5)
        val vm = viewModel(listOf(folder(1L)))
        updates.value = LibraryUpdateState(isWorking = true, addedFolderIds = setOf(1L))
        val whileArriving = vm.uiState.value.isUpdating

        // Act
        updates.value = LibraryUpdateState(isWorking = true)

        // Assert
        assertThat(whileArriving).isTrue()
        assertThat(vm.uiState.value.isUpdating).isFalse()
    }

    @Test
    fun `names the new folder when it could not be read`() {
        // Arrange (US-044 Scenario 8)
        val vm = viewModel(listOf(folder(1L), folder(2L)))

        // Act
        updates.value = LibraryUpdateState(unreadFolderIds = setOf(2L, 9L))

        // Assert
        assertThat(vm.uiState.value.unreadFolders).containsExactly("Folder 2")
    }
}
