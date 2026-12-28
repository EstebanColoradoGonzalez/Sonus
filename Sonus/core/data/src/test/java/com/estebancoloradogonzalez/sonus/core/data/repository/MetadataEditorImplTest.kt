package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTagEdit
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeManager
import com.estebancoloradogonzalez.sonus.core.data.edit.StorageFullException
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditTransaction
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeAudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeId3DataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.FakePendingTypeStore
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeSafDataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeTagEditJournal
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeTrackFileReservation
import com.estebancoloradogonzalez.sonus.core.data.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.data.id3.RawTrackMetadata
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MetadataEditorImplTest {
    private val steps = mutableListOf<String>()
    private val journal = FakeTagEditJournal(steps)
    private val reservation = FakeTrackFileReservation(steps)
    private val audioFiles = FakeAudioFileDataSource()
    private val pendingTypes = FakePendingTypeStore()
    private val lock = LibraryWriteLock()
    private val trackDao = mockk<TrackDao>(relaxUnitFun = true)
    private val activePlaybackDao = mockk<ActivePlaybackDao>()
    private val sourceFolderDao = mockk<SourceFolderDao>()
    private val permissions = mockk<SafPermissionGateway>()
    private val synchronizer = mockk<CatalogSynchronizer>()

    private val titleEdit = MetadataCommand.EditTags(TRACK_ID, mapOf(TagField.TITLE to "New"), contentType = null)
    private val typeEdit = MetadataCommand.EditTags(TRACK_ID, emptyMap(), ContentType.PODCAST)

    @BeforeEach
    fun setUp() {
        coEvery { trackDao.findById(TRACK_ID) } returns track()
        coEvery { sourceFolderDao.findById(FOLDER_ID) } returns
            SourceFolder(id = FOLDER_ID, treeUri = "tree", displayPath = "Music", dateAddedMs = 1L)
        coEvery { permissions.hasWritePermission("tree") } returns true
        coEvery { synchronizer.applyEdit(any(), any(), any()) } answers {
            steps += "catalog"
            true
        }
    }

    private fun track(availability: TrackAvailability = TrackAvailability.AVAILABLE) =
        Track(
            id = TRACK_ID,
            uri = URI,
            title = "Catalog title",
            artistId = 2L,
            albumId = 1L,
            genreId = 1L,
            contentType = ContentType.MUSIC,
            trackNumber = 4,
            releaseYear = 1990,
            durationMs = 1_000L,
            hasEmbeddedArtwork = false,
            availability = availability,
            sourceFolderId = FOLDER_ID,
            fileLastModifiedMs = 1L,
            dateAddedMs = 1L,
        )

    private fun trackView() =
        TrackView(
            id = TRACK_ID,
            uri = URI,
            title = "Catalog title",
            artistId = 2L,
            artistName = "Catalog artist",
            albumId = 1L,
            albumName = "",
            genreId = 1L,
            genreName = "",
            contentType = ContentType.MUSIC,
            trackNumber = 4,
            durationMs = 1_000L,
            hasEmbeddedArtwork = false,
            availability = TrackAvailability.AVAILABLE,
            fileLastModifiedMs = 1,
        )

    private fun metadata(availability: TrackAvailability = TrackAvailability.AVAILABLE) =
        RawTrackMetadata(
            title = "File title",
            artistName = "Artist",
            albumName = null,
            genreName = null,
            contentType = ContentType.UNKNOWN,
            trackNumber = 7,
            releaseYear = 1994,
            durationMs = 1_000L,
            hasEmbeddedArtwork = false,
            availability = availability,
        )

    private fun TestScope.editor(
        metadata: RawTrackMetadata = metadata(),
        isMissing: Boolean = false,
    ): MetadataEditorImpl {
        val id3 = FakeId3DataSource(mapOf(URI to metadata))
        return MetadataEditorImpl(
            trackDao = trackDao,
            activePlaybackDao = activePlaybackDao,
            sourceFolderDao = sourceFolderDao,
            transaction = TagEditTransaction(journal, audioFiles, id3, synchronizer),
            pendingTypes = PendingTypeManager(pendingTypes, trackDao, synchronizer),
            audioFiles = audioFiles,
            id3DataSource = id3,
            safDataSource = FakeSafDataSource(missingUris = if (isMissing) setOf(URI) else emptySet()),
            permissions = permissions,
            reservation = reservation,
            libraryWriteLock = lock,
            dispatcherProvider = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
        )
    }

    private fun failure(error: DomainError) = OperationResult.Failure(error)

    @Nested
    inner class Loading {
        @Test
        fun `shows what the file says and the type of the library when it can be read`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                val result = editor.load(TRACK_ID)

                // Assert
                val loaded = (result as OperationResult.Success).data
                assertThat(loaded.tags)
                    .containsExactly(
                        TagField.TITLE,
                        "File title",
                        TagField.ARTIST,
                        "Artist",
                        TagField.TRACK_NUMBER,
                        "7",
                        TagField.YEAR,
                        "1994",
                    )
                assertThat(loaded.contentType).isEqualTo(ContentType.MUSIC)
                assertThat(loaded.areTagsEditable).isTrue()
            }

        @Test
        fun `shows what the library says when the file cannot be read`() =
            runTest {
                // Arrange
                coEvery { activePlaybackDao.trackViewById(TRACK_ID) } returns trackView()
                audioFiles.formatError = IOException()

                // Act
                val result = editor(metadata(TrackAvailability.UNSUPPORTED)).load(TRACK_ID)

                // Assert
                val loaded = (result as OperationResult.Success).data
                assertThat(loaded.tags)
                    .containsExactly(
                        TagField.TITLE,
                        "Catalog title",
                        TagField.ARTIST,
                        "Catalog artist",
                        TagField.TRACK_NUMBER,
                        "4",
                        TagField.YEAR,
                        "1990",
                    )
                assertThat(loaded.areTagsEditable).isTrue()
            }

        @Test
        fun `only lets change the type when the format is another`() =
            runTest {
                // Arrange
                audioFiles.format = null

                // Act
                val result = editor().load(TRACK_ID)

                // Assert
                assertThat((result as OperationResult.Success).data.areTagsEditable).isFalse()
            }

        @Test
        fun `fails when the track is gone`() =
            runTest {
                // Arrange
                coEvery { trackDao.findById(TRACK_ID) } returns track(TrackAvailability.MISSING)

                // Act
                val result = editor().load(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.EntityNotFound("track", TRACK_ID)))
            }
    }

    @Nested
    inner class Saving {
        @Test
        fun `writes the file, then the library and frees it when everything goes well`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                val result = editor.edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(steps)
                    .containsExactly(
                        "reserveInterrupted 0",
                        "reserve",
                        "prepare",
                        "apply",
                        "catalog",
                        "close",
                        "release",
                    )
                    .inOrder()
            }

        @Test
        fun `takes everything the file says when it was written`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                editor.edit(titleEdit)

                // Assert
                coVerify {
                    synchronizer.applyEdit(
                        TRACK_ID,
                        match {
                            it.artistName == "Artist" && it.fileLastModifiedMs == 99L && it.sourceFolderId == FOLDER_ID
                        },
                        null,
                    )
                }
            }
    }

    @Nested
    inner class Refusing {
        @Test
        fun `reports that the track is gone first when there is a scan too`() =
            runTest {
                // Arrange
                coEvery { trackDao.findById(TRACK_ID) } returns null

                // Act
                val result = lock.whenFree { editor().edit(titleEdit) }

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.EntityNotFound("track", TRACK_ID)))
            }

        @Test
        fun `does not save when a scan is running`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                val result = lock.whenFree { editor.edit(titleEdit) }

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.ScanInProgress))
                assertThat(steps).isEmpty()
            }

        @Test
        fun `fails without throwing when the library cannot be read`() =
            runTest {
                // Arrange
                coEvery { trackDao.findById(TRACK_ID) } throws SQLiteException()

                // Act
                val result = editor().edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TagWriteFailed))
            }

        @Test
        fun `reports the current track first when there is no permission either`() =
            runTest {
                // Arrange
                reservation.current = TRACK_ID
                coEvery { permissions.hasWritePermission("tree") } returns false

                // Act
                val result = editor().edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TrackInUse))
                assertThat(steps).doesNotContain("prepare")
            }

        @Test
        fun `reports the permission first when the file is missing too`() =
            runTest {
                // Arrange
                coEvery { permissions.hasWritePermission("tree") } returns false

                // Act
                val result = editor(isMissing = true).edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.PermissionRevoked))
                assertThat(steps).doesNotContain("prepare")
                assertThat(steps.last()).isEqualTo("release")
            }

        @Test
        fun `marks the track when its file is gone`() =
            runTest {
                // Arrange
                val editor = editor(isMissing = true)

                // Act
                val result = editor.edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.FileUnavailable))
                coVerify { trackDao.updateAvailability(TRACK_ID, TrackAvailability.MISSING) }
            }
    }

    @Nested
    inner class Failing {
        @Test
        fun `changes nothing when there is no room for the copies`() =
            runTest {
                // Arrange
                journal.prepareError = StorageFullException()

                // Act
                val result = editor().edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.StorageFull))
                assertThat(steps).containsNoneOf("apply", "undo", "catalog")
                assertThat(journal.registered).isEmpty()
            }

        @Test
        fun `puts the original back when writing fails`() =
            runTest {
                // Arrange
                journal.applyError = IOException()

                // Act
                val result = editor().edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TagWriteFailed))
                assertThat(steps).containsAtLeast("apply", "undo", "close", "release").inOrder()
                assertThat(steps).doesNotContain("catalog")
            }

        @Test
        fun `puts the original back when the library cannot be saved`() =
            runTest {
                // Arrange
                coEvery { synchronizer.applyEdit(any(), any(), any()) } throws SQLiteException()

                // Act
                val result = editor().edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TagWriteFailed))
                assertThat(steps).containsAtLeast("apply", "undo", "close", "release").inOrder()
            }

        @Test
        fun `tries again later to put the original back when it cannot now`() =
            runTest {
                // Arrange
                journal.applyError = IOException()
                journal.undoError = IOException()
                val editor = editor()
                editor.edit(titleEdit)
                journal.undoError = null
                steps.clear()

                // Act
                lock.whenFree { editor.recoverInterrupted() }

                // Assert
                assertThat(steps).containsExactly("reserve", "undo", "close", "release").inOrder()
                assertThat(journal.registered).isEmpty()
            }

        @Test
        fun `does not lose the original when an edit is still pending`() =
            runTest {
                // Arrange
                journal.applyError = IOException()
                journal.undoError = IOException()
                val editor = editor()
                editor.edit(titleEdit)
                steps.clear()

                // Act
                val result = editor.edit(titleEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TagWriteFailed))
                assertThat(steps).doesNotContain("prepare")
                assertThat(journal.registered).hasSize(1)
            }
    }

    /** The artwork goes with the tags and the type (US-043 RN-07). */
    @Nested
    inner class ChangingArtwork {
        private val image = ArtworkChange.Replace(PreparedArtwork(byteArrayOf(1), width = 1, height = 1))
        private val artworkEdit = typeEdit.copy(artwork = image)

        @Test
        fun `writes the file when only the artwork and the type change`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                val result = editor.edit(artworkEdit)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(journal.preparedArtwork).isEqualTo(image)
                assertThat(journal.writtenType).isEqualTo(ContentType.PODCAST)
                coVerify { synchronizer.applyEdit(TRACK_ID, any(), ContentType.PODCAST) }
            }

        @Test
        fun `does not change the artwork when the track is the current one`() =
            runTest {
                // Arrange
                reservation.current = TRACK_ID

                // Act
                val result = editor().edit(artworkEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TrackInUse))
                assertThat(steps).containsNoneOf("prepare", "catalog")
            }

        @Test
        fun `keeps the file and the library as they were when the image cannot be written`() =
            runTest {
                // Arrange
                journal.applyError = IOException()

                // Act
                val result = editor().edit(artworkEdit)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TagWriteFailed))
                assertThat(steps).contains("undo")
                assertThat(steps).doesNotContain("catalog")
                assertThat(pendingTypes.trackIds()).isEmpty()
            }

        @Test
        fun `saves a track when whoever asks already has the turn`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                val result = lock.whenFree { editor.editWithinTurn(artworkEdit) }

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
            }

        @Test
        fun `says where the artwork is only when the file carries any`() =
            runTest {
                // Arrange
                val with = editor(metadata().copy(hasEmbeddedArtwork = true))
                val without = editor()

                // Act
                val artworks = listOf(with, without).map { (it.load(TRACK_ID) as OperationResult.Success).data.artwork }

                // Assert
                assertThat(artworks).containsExactly(ArtworkSource(URI, 1L), null).inOrder()
            }

        @Test
        fun `takes a file for not editable only when its format is another`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                val known = editor.isEditable(URI)
                audioFiles.format = null
                val other = editor.isEditable(URI)
                audioFiles.formatError = IOException()
                val unreadable = editor.isEditable(URI)

                // Assert
                assertThat(listOf(known, other, unreadable)).containsExactly(true, false, true).inOrder()
            }
    }

    @Nested
    inner class Recovering {
        private val interrupted = PendingTagEdit(TRACK_ID, URI, ContentType.PODCAST)

        @Test
        fun `finishes the edit with its type when it was interrupted`() =
            runTest {
                // Arrange
                journal.interrupt(interrupted)

                // Act
                editor().recoverInterrupted()

                // Assert
                assertThat(steps)
                    .containsExactly("reserveInterrupted 1", "apply", "catalog", "close", "release")
                    .inOrder()
                coVerify { synchronizer.applyEdit(TRACK_ID, any(), ContentType.PODCAST) }
            }

        @Test
        fun `lets the engine open files when there is nothing to recover`() =
            runTest {
                // Arrange
                val editor = editor()

                // Act
                editor.recoverInterrupted()

                // Assert
                assertThat(steps).containsExactly("reserveInterrupted 0")
            }

        @Test
        fun `keeps the edit for later when it fails and the file exists`() =
            runTest {
                // Arrange
                journal.interrupt(interrupted)
                journal.applyError = IOException()

                // Act
                editor().recoverInterrupted()

                // Assert
                assertThat(journal.registered).hasSize(1)
                assertThat(steps.last()).isEqualTo("release")
            }

        @Test
        fun `forgets the edit when its file is gone`() =
            runTest {
                // Arrange
                journal.interrupt(interrupted)
                journal.applyError = IOException()

                // Act
                editor(isMissing = true).recoverInterrupted()

                // Assert
                assertThat(journal.registered).isEmpty()
            }
    }

    /** The type that is in the library but not in the file (US-046). The one of the library is always `MUSIC`. */
    @Nested
    inner class WritingPendingTypes {
        @BeforeEach
        fun setUp() {
            pendingTypes.add(TRACK_ID)
        }

        @Test
        fun `writes the type of the library without changing it there when the file says another`() =
            runTest {
                // Arrange (Scenario 1)
                val editor = editor()

                // Act
                val result = editor.writePendingType(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(journal.writtenType).isEqualTo(ContentType.MUSIC)
                assertThat(pendingTypes.trackIds()).isEmpty()
                coVerify { synchronizer.applyEdit(TRACK_ID, any(), null) }
            }

        @Test
        fun `forgets it without writing when the file already says it, even if it is playing`() =
            runTest {
                // Arrange (RN-06)
                reservation.current = TRACK_ID
                audioFiles.contentType = ContentType.MUSIC

                // Act
                val result = editor().writePendingType(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(steps).containsExactly("reserveInterrupted 0")
                assertThat(pendingTypes.trackIds()).isEmpty()
            }

        @Test
        fun `keeps it pending when the track is the current one`() =
            runTest {
                // Arrange (Scenario 5)
                reservation.current = TRACK_ID

                // Act
                val result = editor().writePendingType(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TrackInUse))
                assertThat(steps).doesNotContain("prepare")
                assertThat(pendingTypes.trackIds()).containsExactly(TRACK_ID)
            }

        @Test
        fun `keeps it pending and the file as it was when it cannot be written`() =
            runTest {
                // Arrange (Scenario 6)
                journal.applyError = IOException()

                // Act
                val result = editor().writePendingType(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.TagWriteFailed))
                assertThat(steps).containsAtLeast("apply", "undo", "close", "release").inOrder()
                assertThat(pendingTypes.trackIds()).containsExactly(TRACK_ID)
            }

        @Test
        fun `keeps it pending when there is no permission to write`() =
            runTest {
                // Arrange (Scenario 7)
                coEvery { permissions.hasWritePermission("tree") } returns false

                // Act
                val result = editor().writePendingType(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(failure(DomainError.PermissionRevoked))
                assertThat(pendingTypes.trackIds()).containsExactly(TRACK_ID)
            }

        @Test
        fun `keeps it pending when the type changes again while it is written`() =
            runTest {
                // Arrange (RN-06)
                coEvery { synchronizer.applyEdit(any(), any(), any()) } answers {
                    coEvery { trackDao.findById(TRACK_ID) } returns track().copy(contentType = ContentType.PODCAST)
                    true
                }

                // Act
                editor().writePendingType(TRACK_ID)

                // Assert
                assertThat(pendingTypes.trackIds()).containsExactly(TRACK_ID)
            }

        @Test
        fun `does not touch the file when its type is not pending`() =
            runTest {
                // Arrange (RN-12)
                pendingTypes.remove(TRACK_ID)

                // Act
                val result = editor().writePendingType(TRACK_ID)

                // Assert
                assertThat(result).isEqualTo(OperationResult.Success(Unit))
                assertThat(steps).containsExactly("reserveInterrupted 0")
            }

        @Test
        fun `goes too when anything else is saved`() =
            runTest {
                // Arrange (RN-05)
                val editor = editor()

                // Act
                editor.edit(titleEdit)

                // Assert
                assertThat(journal.writtenType).isEqualTo(ContentType.MUSIC)
                assertThat(pendingTypes.trackIds()).isEmpty()
            }

        @Test
        fun `is still pending when the rest cannot be saved`() =
            runTest {
                // Arrange (RN-05)
                journal.applyError = IOException()

                // Act
                editor().edit(titleEdit)

                // Assert
                assertThat(pendingTypes.trackIds()).containsExactly(TRACK_ID)
            }
    }

    private companion object {
        const val TRACK_ID = 5L
        const val FOLDER_ID = 3L
        const val URI = "content://doc/a"
    }
}
