package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeManager
import com.estebancoloradogonzalez.sonus.core.data.fake.FakePendingTypeStore
import com.estebancoloradogonzalez.sonus.core.data.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrackTypeRepositoryImplTest {
    private val store = FakePendingTypeStore()
    private val trackDao = mockk<TrackDao>()
    private val sourceFolderDao = mockk<SourceFolderDao>()
    private val synchronizer = mockk<CatalogSynchronizer>()
    private val editor = mockk<MetadataEditor>()
    private val permissions = mockk<SafPermissionGateway>()

    @BeforeEach
    fun setUp() {
        coEvery { trackDao.findById(TRACK_ID) } returns track()
        coEvery { sourceFolderDao.findById(FOLDER_ID) } returns
            SourceFolder(id = FOLDER_ID, treeUri = "tree", displayPath = "Music", dateAddedMs = 1L)
        coEvery { synchronizer.applyEdit(any(), any(), any()) } returns true
        coEvery { editor.isEditable(URI) } returns true
        coEvery { permissions.hasWritePermission("tree") } returns true
    }

    private fun track(availability: TrackAvailability = TrackAvailability.AVAILABLE) =
        TrackBuilder()
            .withId(TRACK_ID)
            .withUri(URI)
            .withSourceFolderId(FOLDER_ID)
            .withContentType(ContentType.UNKNOWN)
            .withAvailability(availability)
            .build()

    private fun TestScope.repository() =
        TrackTypeRepositoryImpl(
            trackDao = trackDao,
            sourceFolderDao = sourceFolderDao,
            pendingTypes = PendingTypeManager(store, trackDao, synchronizer),
            store = store,
            metadataEditor = editor,
            permissions = permissions,
            dispatcherProvider = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
        )

    @Test
    fun `changes the library and remembers the file when its format has a place for the type`() =
        runTest {
            // Arrange (Scenario 1)
            val repository = repository()

            // Act
            val result = repository.change(TRACK_ID, ContentType.PODCAST)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(store.trackIds()).containsExactly(TRACK_ID)
            coVerify { synchronizer.applyEdit(TRACK_ID, null, ContentType.PODCAST) }
        }

    @Test
    fun `changes only the library when the format has no place for the type`() =
        runTest {
            // Arrange (Scenario 9)
            coEvery { editor.isEditable(URI) } returns false

            // Act
            val result = repository().change(TRACK_ID, ContentType.MUSIC)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(store.trackIds()).isEmpty()
            coVerify { synchronizer.applyEdit(TRACK_ID, null, ContentType.MUSIC) }
        }

    @Test
    fun `fails when the track is gone`() =
        runTest {
            // Arrange
            coEvery { trackDao.findById(TRACK_ID) } returns track(TrackAvailability.MISSING)

            // Act
            val result = repository().change(TRACK_ID, ContentType.MUSIC)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("track", TRACK_ID)))
            assertThat(store.trackIds()).isEmpty()
        }

    @Test
    fun `forgets the pending types when their tracks left the library`() =
        runTest {
            // Arrange (RN-07)
            store.add(TRACK_ID)
            store.add(GONE_ID)
            coEvery { trackDao.findById(GONE_ID) } returns null

            // Act
            val pending = repository().pendingTrackIds()

            // Assert
            assertThat(pending).containsExactly(TRACK_ID)
            assertThat(store.trackIds()).containsExactly(TRACK_ID)
        }

    @Test
    fun `forgets nothing when the library cannot be read`() =
        runTest {
            // Arrange
            store.add(TRACK_ID)
            coEvery { trackDao.findById(TRACK_ID) } throws SQLiteException()

            // Act
            val pending = repository().pendingTrackIds()

            // Assert
            assertThat(pending).isEmpty()
            assertThat(store.trackIds()).containsExactly(TRACK_ID)
        }

    @Test
    fun `says that the file is up to date when nothing is pending`() =
        runTest {
            // Arrange (Scenario 7)
            store.add(GONE_ID)

            // Act
            val state = repository().observeFileState(TRACK_ID).first()

            // Assert
            assertThat(state).isEqualTo(TypeFileState.UP_TO_DATE)
        }

    @Test
    fun `says that the type is pending when the file can be written`() =
        runTest {
            // Arrange (Scenario 7)
            store.add(TRACK_ID)

            // Act
            val state = repository().observeFileState(TRACK_ID).first()

            // Assert
            assertThat(state).isEqualTo(TypeFileState.PENDING)
        }

    @Test
    fun `says that there is no permission when the file cannot be written`() =
        runTest {
            // Arrange (Scenario 7)
            store.add(TRACK_ID)
            coEvery { permissions.hasWritePermission("tree") } returns false

            // Act
            val state = repository().observeFileState(TRACK_ID).first()

            // Assert
            assertThat(state).isEqualTo(TypeFileState.NO_PERMISSION)
        }

    @Test
    fun `only says that the type is pending when the library cannot be read`() =
        runTest {
            // Arrange (Scenario 7)
            store.add(TRACK_ID)
            coEvery { trackDao.findById(TRACK_ID) } throws SQLiteException()

            // Act
            val state = repository().observeFileState(TRACK_ID).first()

            // Assert
            assertThat(state).isEqualTo(TypeFileState.PENDING)
        }

    private companion object {
        const val TRACK_ID = 5L
        const val GONE_ID = 6L
        const val FOLDER_ID = 3L
        const val URI = "content://doc/a"
    }
}
