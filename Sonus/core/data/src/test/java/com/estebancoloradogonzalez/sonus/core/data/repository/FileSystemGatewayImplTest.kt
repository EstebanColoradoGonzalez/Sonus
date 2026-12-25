package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTagEdit
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditTransaction
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeAudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeId3DataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeTagEditJournal
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeTrackFileReservation
import com.estebancoloradogonzalez.sonus.core.data.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.saf.SafDataSource
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackWithdrawal
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.IOException

/** What is done, in order, is written down in [steps]. */
@OptIn(ExperimentalCoroutinesApi::class)
class FileSystemGatewayImplTest {
    private val steps = mutableListOf<String>()
    private val journal = FakeTagEditJournal(steps)
    private val audioFiles = FakeAudioFileDataSource()
    private val lock = LibraryWriteLock()
    private val trackDao = mockk<TrackDao>()
    private val sourceFolderDao = mockk<SourceFolderDao>()
    private val permissions = mockk<SafPermissionGateway>()
    private val synchronizer = mockk<CatalogSynchronizer>()
    private val editor = mockk<MetadataEditor>()
    private val safDataSource = mockk<SafDataSource>()

    /** Like the real one, the engine changes only if the library did. */
    private val withdrawal =
        object : TrackWithdrawal {
            override suspend fun withdraw(
                trackId: TrackId,
                purge: suspend () -> Unit,
            ) {
                purge()
                steps += "engine"
            }
        }

    @BeforeEach
    fun setUp() {
        libraryHasTrack(TrackAvailability.AVAILABLE)
        coEvery { trackDao.findUriById(TRACK_ID) } returns URI
        coEvery { sourceFolderDao.findById(any()) } returns
            SourceFolder(id = 1, treeUri = "tree", displayPath = "Music", dateAddedMs = 1L)
        permissionIs(true)
        fileIsMissing(false)
        coEvery { editor.recoverInterrupted() } answers { steps += "recover" }
        coEvery { synchronizer.remove(TRACK_ID) } answers { steps += "library" }
        audioFiles.onDelete = { steps += "file $it" }
    }

    private fun libraryHasTrack(availability: TrackAvailability?) {
        coEvery { trackDao.findById(TRACK_ID) } returns
            availability?.let { TrackBuilder().withAvailability(it).build().copy(id = TRACK_ID, uri = URI) }
    }

    private fun permissionIs(isGranted: Boolean) {
        coEvery { permissions.hasWritePermission("tree") } returns isGranted
    }

    private fun fileIsMissing(vararg answers: Boolean) {
        coEvery { safDataSource.isMissing(URI) } returnsMany answers.toList()
    }

    private fun TestScope.gateway() =
        FileSystemGatewayImpl(
            trackDao = trackDao,
            sourceFolderDao = sourceFolderDao,
            catalogSynchronizer = synchronizer,
            metadataEditor = editor,
            edits = TagEditTransaction(journal, audioFiles, FakeId3DataSource(), synchronizer),
            audioFiles = audioFiles,
            safDataSource = safDataSource,
            permissions = permissions,
            reservation = FakeTrackFileReservation(steps),
            withdrawal = withdrawal,
            libraryWriteLock = lock,
            dispatcherProvider = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
        )

    private fun failure(error: DomainError) = OperationResult.Failure(error)

    @Nested
    inner class Deleting {
        @Test
        fun `deletes the file before the library and the engine when nothing prevents it`() =
            runTest {
                // Arrange (QA-01)
                val gateway = gateway()

                // Act
                val result = gateway.delete(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(steps)
                    .containsExactly("recover", "reserveForDeletion", "file $URI", "library", "engine", "release")
                    .inOrder()
            }

        @Test
        fun `deletes the file of a track when it is marked as not playable or missing`() =
            runTest {
                // Arrange (QA-09, QA-10)
                val gateway = gateway()
                val marks = listOf(TrackAvailability.UNSUPPORTED, TrackAvailability.MISSING)

                // Act
                val results =
                    marks.map {
                        libraryHasTrack(it)
                        gateway.delete(TRACK_ID)
                    }

                // Assert
                assertThat(results.distinct()).containsExactly(OperationResult.Success(Unit))
            }

        @Test
        fun `takes the track out and tells it when the file was already gone`() =
            runTest {
                // Arrange (QA-10)
                fileIsMissing(true)
                val gateway = gateway()

                // Act
                val result = gateway.delete(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.FileUnavailable))
                assertThat(steps)
                    .containsExactly("recover", "reserveForDeletion", "library", "engine", "release")
                    .inOrder()
            }

        @Test
        fun `takes the track out when the file disappears while deleting it`() =
            runTest {
                // Arrange (QA-10)
                fileIsMissing(false, true)
                audioFiles.onDelete = { throw IOException("Missing file") }
                val gateway = gateway()

                // Act
                val result = gateway.delete(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.FileUnavailable))
                assertThat(steps).containsAtLeast("library", "engine").inOrder()
            }

        @Test
        fun `forgets the copies of an interrupted edit when its file is deleted`() =
            runTest {
                // Arrange
                journal.interrupt(PendingTagEdit(TRACK_ID, URI, contentType = null))
                journal.interrupt(PendingTagEdit(OTHER_ID, "content://other", contentType = null))
                val gateway = gateway()

                // Act
                gateway.delete(TRACK_ID)

                // Assert
                assertThat(journal.registered.keys).containsExactly(OTHER_ID)
            }
    }

    @Nested
    inner class Failing {
        @Test
        fun `changes nothing and can be tried again when the file cannot be deleted`() =
            runTest {
                // Arrange (QA-11)
                audioFiles.onDelete = { throw IOException("Rejected") }
                val gateway = gateway()

                // Act
                val failed = gateway.delete(TRACK_ID)
                val stepsOfFailure = steps.toList()
                audioFiles.onDelete = {}
                val retried = gateway.delete(TRACK_ID)

                // Assert
                assertThat(failed).isEqualTo(failure(DomainError.StorageIo))
                assertThat(stepsOfFailure).containsExactly("recover", "reserveForDeletion", "release").inOrder()
                assertThat(retried).isEqualTo(OperationResult.Success(Unit))
            }

        @Test
        fun `changes nothing when there is no permission`() =
            runTest {
                // Arrange (QA-11)
                permissionIs(false)
                val gateway = gateway()

                // Act
                val result = gateway.delete(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.PermissionRevoked))
                assertThat(steps).containsExactly("recover")
            }

        @Test
        fun `changes nothing when a scan or an edit is in progress`() =
            runTest {
                // Arrange (QA-11)
                val gateway = gateway()

                // Act
                val result = lock.whenFree { gateway.delete(TRACK_ID) }

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.ScanInProgress))
                assertThat(steps).isEmpty()
            }

        @Test
        fun `leaves the engine alone when the library fails and finishes when it is tried again`() =
            runTest {
                // Arrange (QA-13)
                fileIsMissing(false, true)
                coEvery { synchronizer.remove(TRACK_ID) } throws SQLiteException()
                val gateway = gateway()

                // Act
                val failed = gateway.delete(TRACK_ID)
                val stepsOfFailure = steps.toList()
                coEvery { synchronizer.remove(TRACK_ID) } answers { steps += "library" }
                val retried = gateway.delete(TRACK_ID)

                // Assert
                assertThat(failed).isEqualTo(failure(DomainError.CatalogNotUpdated))
                assertThat(stepsOfFailure)
                    .containsExactly("recover", "reserveForDeletion", "file $URI", "release")
                    .inOrder()
                assertThat(retried).isEqualTo(failure(DomainError.FileUnavailable))
                assertThat(steps.takeLast(3)).containsExactly("library", "engine", "release").inOrder()
            }

        @Test
        fun `deletes no file when the track left the library`() =
            runTest {
                // Arrange (QA-17)
                libraryHasTrack(null)
                val gateway = gateway()

                // Act
                val result = gateway.delete(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.EntityNotFound("track", TRACK_ID)))
                assertThat(steps).isEmpty()
            }

        @Test
        fun `tells only the first problem when there are several`() =
            runTest {
                // Arrange (QA-12)
                val gateway = gateway()
                permissionIs(false)
                fileIsMissing(true)

                // Act
                val scanning = lock.whenFree { gateway.delete(TRACK_ID) }
                val withoutPermission = gateway.delete(TRACK_ID)
                libraryHasTrack(null)
                val withoutTrack = lock.whenFree { gateway.delete(TRACK_ID) }

                // Assert
                assertThat(listOf(withoutTrack, scanning, withoutPermission))
                    .containsExactly(
                        failure(DomainError.EntityNotFound("track", TRACK_ID)),
                        failure(DomainError.ScanInProgress),
                        failure(DomainError.PermissionRevoked),
                    ).inOrder()
                assertThat(steps).containsExactly("recover")
            }
    }

    @Nested
    inner class Naming {
        @Test
        fun `tells the name of the file when it can be read`() =
            runTest {
                // Arrange (QA-02)
                audioFiles.readName = { "a.mp3" }
                val gateway = gateway()

                // Act
                val name = gateway.fileNameOf(TRACK_ID)

                // Assert
                assertThat(name).isEqualTo(OperationResult.Success("a.mp3"))
            }

        @Test
        fun `returns the failure when the name cannot be read`() =
            runTest {
                // Arrange (QA-02)
                val gateway = gateway()
                val errors = listOf(IOException(), SecurityException(), SQLiteException())

                // Act
                val names =
                    errors.map { error ->
                        audioFiles.readName = { throw error }
                        gateway.fileNameOf(TRACK_ID)
                    }

                // Assert
                assertThat(names)
                    .containsExactly(
                        failure(DomainError.StorageIo),
                        failure(DomainError.PermissionRevoked),
                        failure(DomainError.StorageIo),
                    ).inOrder()
            }
    }

    private companion object {
        const val TRACK_ID = 7L
        const val OTHER_ID = 8L
        const val URI = "content://doc/a"
    }
}
