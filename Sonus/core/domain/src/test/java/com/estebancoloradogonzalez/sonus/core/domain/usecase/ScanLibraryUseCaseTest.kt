package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.LibraryCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeCatalogRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeMetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeScanStateEmitter
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSourceFolderRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.libraryUpdatesWith
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScanLibraryUseCaseTest {
    private val editor = FakeMetadataEditor()
    private val lock = LibraryWriteLock()
    private val libraryUpdates = libraryUpdatesWith()

    private fun scanLibrary(
        folders: FakeSourceFolderRepository,
        catalog: FakeCatalogRepository,
        emitter: FakeScanStateEmitter,
    ) = ScanLibraryUseCase(folders, catalog, emitter, editor, lock, libraryUpdates)

    @Test
    fun `starts once the track that is being saved is finished when a scan is requested meanwhile`() =
        runTest {
            // Arrange (US-031 RN-10)
            val summary = ScanSummary(added = 0, purged = 0, unsupported = 0, orphanDimsPurged = 0)
            val catalog = FakeCatalogRepository(OperationResult.Success(summary))
            val emitter = FakeScanStateEmitter()
            val useCase = scanLibrary(FakeSourceFolderRepository(), catalog, emitter)
            val saving = CompletableDeferred<Unit>()
            launch { lock.whenFree { saving.await() } }
            runCurrent()

            // Act
            launch { useCase(LibraryCommand.Scan()) }
            runCurrent()
            val emissionsWhileSaving = emitter.emissions.toList()
            saving.complete(Unit)
            advanceUntilIdle()

            // Assert
            assertThat(emissionsWhileSaving).isEmpty()
            assertThat(emitter.emissions.last()).isEqualTo(ScanState.Finished(summary))
        }

    @Test
    fun `recovers the interrupted edits before reading the files when it scans`() =
        runTest {
            // Arrange
            val catalog = FakeCatalogRepository(OperationResult.Failure(DomainError.PermissionRevoked))
            val useCase = scanLibrary(FakeSourceFolderRepository(), catalog, FakeScanStateEmitter())

            // Act
            useCase(LibraryCommand.Scan())

            // Assert
            assertThat(editor.recoveryCount).isEqualTo(1)
        }

    @Test
    fun `returns Success and publishes Scanning then Finished when the scan completes`() =
        runTest {
            // Arrange (AC1)
            val summary = ScanSummary(added = 3, purged = 0, unsupported = 1, orphanDimsPurged = 0)
            val sourceFolders = FakeSourceFolderRepository()
            sourceFolders.add(
                SourceFolder(treeUri = "content://tree/music", displayPath = "Music", dateAddedMs = 1L),
            )
            val catalog = FakeCatalogRepository(OperationResult.Success(summary))
            val emitter = FakeScanStateEmitter()
            val useCase = scanLibrary(sourceFolders, catalog, emitter)

            // Act
            val result = useCase(LibraryCommand.Scan(ScanMode.FULL))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(summary))
            assertThat(catalog.receivedMode).isEqualTo(ScanMode.FULL)
            assertThat(catalog.receivedFolders).hasSize(1)
            assertThat(emitter.emissions.first()).isEqualTo(ScanState.Scanning(processed = 0, total = null))
            assertThat(emitter.emissions.last()).isEqualTo(ScanState.Finished(summary))
        }

    @Test
    fun `returns Failure and publishes Aborted when a folder loses access`() =
        runTest {
            // Arrange (AC5)
            val error = DomainError.ScanAborted(DomainError.PermissionRevoked)
            val catalog = FakeCatalogRepository(OperationResult.Failure(error))
            val emitter = FakeScanStateEmitter()
            val useCase = scanLibrary(FakeSourceFolderRepository(), catalog, emitter)

            // Act
            val result = useCase(LibraryCommand.Scan(ScanMode.FULL))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(error))
            assertThat(emitter.emissions.last()).isEqualTo(ScanState.Aborted(error))
        }

    @Test
    fun `lets the automatic update go on when the scan ends`() =
        runTest {
            // Arrange (US-044 RN-04)
            val catalog = FakeCatalogRepository()
            val updates = libraryUpdatesWith(catalog, lock = lock, dispatcher = StandardTestDispatcher(testScheduler))
            val folders = FakeSourceFolderRepository()
            val useCase = ScanLibraryUseCase(folders, catalog, FakeScanStateEmitter(), editor, lock, updates)

            // Act
            useCase(LibraryCommand.Scan())
            advanceUntilIdle()

            // Assert
            assertThat(catalog.updates).hasSize(1)
        }
}
