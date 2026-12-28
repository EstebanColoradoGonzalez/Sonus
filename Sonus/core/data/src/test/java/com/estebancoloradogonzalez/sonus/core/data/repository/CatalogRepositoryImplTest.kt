package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteFullException
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeId3DataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeSafDataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.RecordingScanStateEmitter
import com.estebancoloradogonzalez.sonus.core.data.fake.SettableTimeProvider
import com.estebancoloradogonzalez.sonus.core.data.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.data.id3.RawTrackMetadata
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.FolderContent
import com.estebancoloradogonzalez.sonus.core.data.local.saf.DiscoveredFile
import com.estebancoloradogonzalez.sonus.core.data.local.saf.FileStamp
import com.estebancoloradogonzalez.sonus.core.data.scan.FileSettling
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.estebancoloradogonzalez.sonus.core.domain.model.ScannedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.WaitingFiles
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogRepositoryImplTest {
    private val synchronizer = mockk<CatalogSynchronizer>()
    private val time = SettableTimeProvider(NOW_MS)
    private val settling = FileSettling(time)
    private val unchanged = ScanSummary(added = 0, purged = 0, unsupported = 0, orphanDimsPurged = 0)

    private fun folder(
        id: Long,
        treeUri: String,
    ) = SourceFolder(id = id, treeUri = treeUri, displayPath = "F$id", dateAddedMs = id)

    private fun available(uri: String) =
        RawTrackMetadata(
            title = uri,
            artistName = "Artist",
            albumName = "Album",
            genreName = "Genre",
            contentType = ContentType.UNKNOWN,
            trackNumber = 1,
            releaseYear = 2020,
            durationMs = 1_000L,
            hasEmbeddedArtwork = false,
            availability = TrackAvailability.AVAILABLE,
        )

    private fun unsupported(uri: String) = available(uri).copy(availability = TrackAvailability.UNSUPPORTED)

    private fun repository(
        saf: FakeSafDataSource,
        id3: FakeId3DataSource,
        emitter: RecordingScanStateEmitter = RecordingScanStateEmitter(),
        scheduler: TestCoroutineScheduler,
    ) = CatalogRepositoryImpl(
        safDataSource = saf,
        id3DataSource = id3,
        catalogSynchronizer = synchronizer,
        fileSettling = settling,
        scanStateEmitter = emitter,
        dispatcherProvider = TestDispatcherProvider(UnconfinedTestDispatcher(scheduler)),
    )

    @Test
    fun `scans every file, keeps unsupported ones and reports deterministic progress`() =
        runTest {
            // Arrange (AC3/AC7) — one available, one unsupported file under a single folder
            val treeUri = "content://tree/music"
            val fileA = DiscoveredFile("content://doc/a", "audio/mpeg", 10L)
            val fileB = DiscoveredFile("content://doc/b", "audio/x-weird", 20L)
            val saf = FakeSafDataSource(mapOf(treeUri to listOf(fileA, fileB)))
            val id3 =
                FakeId3DataSource(
                    mapOf(fileA.uri to available(fileA.uri), fileB.uri to unsupported(fileB.uri)),
                )
            val emitter = RecordingScanStateEmitter()
            val summary = ScanSummary(added = 2, purged = 0, unsupported = 1, orphanDimsPurged = 0)
            val processedSlot = slot<List<ScannedTrack>>()
            val discoveredSlot = slot<List<FolderContent>>()
            coEvery { synchronizer.sync(capture(processedSlot), capture(discoveredSlot)) } returns summary

            // Act
            val result =
                repository(saf, id3, emitter, testScheduler)
                    .synchronize(listOf(folder(1L, treeUri)), ScanMode.FULL)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(summary))
            assertThat(processedSlot.captured).hasSize(2)
            assertThat(processedSlot.captured.map { it.availability })
                .containsExactly(TrackAvailability.AVAILABLE, TrackAvailability.UNSUPPORTED)
            assertThat(discoveredSlot.captured).containsExactly(FolderContent(1L, setOf(fileA.uri, fileB.uri)))
            assertThat(emitter.emissions.first()).isEqualTo(ScanState.Scanning(processed = 0, total = null))
            assertThat(emitter.emissions).contains(ScanState.Scanning(processed = 2, total = 2))
            assertThat(emitter.emissions.last()).isEqualTo(ScanState.Syncing)
        }

    @Test
    fun `returns ScanAborted when a folder loses SAF access`() =
        runTest {
            // Arrange
            val saf = FakeSafDataSource(unreadTrees = setOf("content://tree/x"))

            // Act
            val result =
                repository(saf, FakeId3DataSource(), scheduler = testScheduler)
                    .synchronize(listOf(folder(1L, "content://tree/x")), ScanMode.FULL)

            // Assert
            assertThat(result)
                .isEqualTo(OperationResult.Failure(DomainError.ScanAborted(DomainError.PermissionRevoked)))
        }

    @Test
    fun `skips unchanged files without re-reading their metadata when INCREMENTAL`() =
        runTest {
            // Arrange (AC1) — 'a' is unchanged (mtime == fingerprint), 'b' is new
            val treeUri = "content://tree/music"
            val fileA = DiscoveredFile("content://doc/a", "audio/mpeg", 10L)
            val fileB = DiscoveredFile("content://doc/b", "audio/mpeg", 20L)
            val saf = FakeSafDataSource(mapOf(treeUri to listOf(fileA, fileB)))
            val id3 = FakeId3DataSource(mapOf(fileB.uri to available(fileB.uri)))
            val processedSlot = slot<List<ScannedTrack>>()
            val discoveredSlot = slot<List<FolderContent>>()
            coEvery { synchronizer.indexedFingerprints() } returns mapOf(fileA.uri to 10L)
            coEvery { synchronizer.sync(capture(processedSlot), capture(discoveredSlot)) } returns
                ScanSummary(added = 1, purged = 0, unsupported = 0, orphanDimsPurged = 0)

            // Act
            repository(saf, id3, scheduler = testScheduler)
                .synchronize(listOf(folder(1L, treeUri)), ScanMode.INCREMENTAL)

            // Assert — unchanged 'a' never re-read nor processed, yet still discovered (not purged)
            assertThat(id3.readUris).containsExactly(fileB.uri)
            assertThat(processedSlot.captured.map { it.uri }).containsExactly(fileB.uri)
            assertThat(discoveredSlot.captured).containsExactly(FolderContent(1L, setOf(fileA.uri, fileB.uri)))
        }

    @Test
    fun `re-reads and processes a modified file when INCREMENTAL`() =
        runTest {
            // Arrange (AC2) — 'a' exists but its on-disk mtime is newer than the fingerprint
            val treeUri = "content://tree/music"
            val fileA = DiscoveredFile("content://doc/a", "audio/mpeg", 99L)
            val saf = FakeSafDataSource(mapOf(treeUri to listOf(fileA)))
            val id3 = FakeId3DataSource(mapOf(fileA.uri to available(fileA.uri)))
            val processedSlot = slot<List<ScannedTrack>>()
            coEvery { synchronizer.indexedFingerprints() } returns mapOf(fileA.uri to 10L)
            coEvery { synchronizer.sync(capture(processedSlot), any()) } returns
                ScanSummary(added = 0, purged = 0, unsupported = 0, orphanDimsPurged = 0)

            // Act
            repository(saf, id3, scheduler = testScheduler)
                .synchronize(listOf(folder(1L, treeUri)), ScanMode.INCREMENTAL)

            // Assert — the changed file is re-extracted and handed to the writer
            assertThat(id3.readUris).containsExactly(fileA.uri)
            assertThat(processedSlot.captured.map { it.uri }).containsExactly(fileA.uri)
        }

    @Test
    fun `processes a file with no fingerprint when INCREMENTAL`() =
        runTest {
            // Arrange (AC3) — 'c' is brand new, or marked as not playable (US-029): no fingerprint for its URI
            val treeUri = "content://tree/music"
            val fileC = DiscoveredFile("content://doc/c", "audio/mpeg", 5L)
            val saf = FakeSafDataSource(mapOf(treeUri to listOf(fileC)))
            val id3 = FakeId3DataSource(mapOf(fileC.uri to available(fileC.uri)))
            val processedSlot = slot<List<ScannedTrack>>()
            coEvery { synchronizer.indexedFingerprints() } returns emptyMap()
            coEvery { synchronizer.sync(capture(processedSlot), any()) } returns
                ScanSummary(added = 1, purged = 0, unsupported = 0, orphanDimsPurged = 0)

            // Act
            repository(saf, id3, scheduler = testScheduler)
                .synchronize(listOf(folder(1L, treeUri)), ScanMode.INCREMENTAL)

            // Assert
            assertThat(id3.readUris).containsExactly(fileC.uri)
            assertThat(processedSlot.captured.map { it.uri }).containsExactly(fileC.uri)
        }

    @Test
    fun `processes every discovered file without consulting fingerprints when FULL`() =
        runTest {
            // Arrange (AC8) — a file whose mtime would match a fingerprint is still fully processed
            val treeUri = "content://tree/music"
            val fileA = DiscoveredFile("content://doc/a", "audio/mpeg", 10L)
            val saf = FakeSafDataSource(mapOf(treeUri to listOf(fileA)))
            val id3 = FakeId3DataSource(mapOf(fileA.uri to available(fileA.uri)))
            val processedSlot = slot<List<ScannedTrack>>()
            coEvery { synchronizer.sync(capture(processedSlot), any()) } returns
                ScanSummary(added = 0, purged = 0, unsupported = 0, orphanDimsPurged = 0)

            // Act
            repository(saf, id3, scheduler = testScheduler)
                .synchronize(listOf(folder(1L, treeUri)), ScanMode.FULL)

            // Assert — FULL never diffs by fingerprint; every file is re-read
            assertThat(id3.readUris).containsExactly(fileA.uri)
            assertThat(processedSlot.captured.map { it.uri }).containsExactly(fileA.uri)
            coVerify(exactly = 0) { synchronizer.indexedFingerprints() }
        }

    /** The folder [MUSIC_TREE], with those files. */
    private fun musicWith(vararg files: DiscoveredFile) = FakeSafDataSource(mapOf(MUSIC_TREE to files.toList()))

    private fun song(
        name: String,
        lastModifiedMs: Long = 10L,
    ) = DiscoveredFile("content://doc/$name", "audio/mpeg", lastModifiedMs, sizeBytes = 100L)

    /** What the writer is asked to save, and the folders whose missing tracks it may remove, call by call. */
    private fun recordWrites(): List<Pair<List<String>, List<FolderContent>>> {
        val writes = mutableListOf<Pair<List<String>, List<FolderContent>>>()
        coEvery { synchronizer.knownFingerprints() } returns emptyMap()
        coEvery { synchronizer.indexedFingerprints() } returns emptyMap()
        coEvery { synchronizer.sync(any(), any()) } answers {
            writes += firstArg<List<ScannedTrack>>().map { it.uri } to secondArg()
            unchanged
        }
        return writes
    }

    @Test
    fun `goes on with the other folders keeping the tracks of one when it cannot be read`() =
        runTest {
            // Arrange (US-044 Scenario 8)
            val writes = recordWrites()
            val saf = musicWith(song("a")).apply { unreadTrees = setOf(CARD_TREE) }

            // Act
            val result =
                repository(saf, FakeId3DataSource(), scheduler = testScheduler)
                    .synchronize(listOf(folder(1L, MUSIC_TREE), folder(2L, CARD_TREE)), ScanMode.INCREMENTAL)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(unchanged.copy(unreadFolders = listOf("F2"))))
            assertThat(writes)
                .containsExactly(listOf("content://doc/a") to listOf(FolderContent(1L, setOf("content://doc/a"))))
        }

    @Test
    fun `returns ScanAborted when the catalog cannot be written`() =
        runTest {
            // Arrange (US-044 Scenario 11)
            coEvery { synchronizer.knownFingerprints() } returns emptyMap()
            coEvery { synchronizer.sync(any(), any()) } throws SQLiteFullException()

            // Act
            val result =
                repository(musicWith(song("a")), FakeId3DataSource(), scheduler = testScheduler)
                    .update(listOf(folder(1L, MUSIC_TREE)))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.ScanAborted(DomainError.StorageIo)))
        }

    @Test
    fun `removes what is gone and then saves in silent small batches when it updates`() =
        runTest {
            // Arrange (US-044 RN-06)
            val writes = recordWrites()
            val emitter = RecordingScanStateEmitter()
            val files = (1..120).map { song("$it") }.toTypedArray()

            // Act
            val result =
                repository(musicWith(*files), FakeId3DataSource(), emitter, testScheduler)
                    .update(listOf(folder(1L, MUSIC_TREE)))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(emptySet<Long>()))
            assertThat(writes.map { it.first.size }).containsExactly(0, 50, 50, 20).inOrder()
            assertThat(writes.map { it.second.size }).containsExactly(1, 0, 0, 0).inOrder()
            assertThat(emitter.emissions).isEmpty()
        }

    @Test
    fun `tells which folders could not be read when it updates`() =
        runTest {
            // Arrange
            recordWrites()
            val saf = musicWith(song("a")).apply { unreadTrees = setOf(CARD_TREE) }

            // Act
            val result =
                repository(saf, FakeId3DataSource(), scheduler = testScheduler)
                    .update(listOf(folder(1L, MUSIC_TREE), folder(2L, CARD_TREE)))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(setOf(2L)))
        }

    @Test
    fun `reads only what changed when it updates`() =
        runTest {
            // Arrange (US-044 RN-03)
            recordWrites()
            coEvery { synchronizer.knownFingerprints() } returns mapOf("content://doc/a" to 10L)
            val id3 = FakeId3DataSource()

            // Act
            repository(musicWith(song("a"), song("b")), id3, scheduler = testScheduler)
                .update(listOf(folder(1L, MUSIC_TREE)))

            // Assert
            assertThat(id3.readUris).containsExactly("content://doc/b")
        }

    @Test
    fun `leaves a file for later when it is still being copied`() =
        runTest {
            // Arrange (US-044 RN-10)
            val writes = recordWrites()
            val repository =
                repository(
                    musicWith(song("a", lastModifiedMs = NOW_MS - 1_000)),
                    FakeId3DataSource(),
                    scheduler = testScheduler,
                )
            repository.update(listOf(folder(1L, MUSIC_TREE)))
            val whileCopying = repository.waitingFiles()

            // Act
            time.nowMs += 3_000
            val onceCopied = repository.waitingFiles()

            // Assert
            assertThat(writes.flatMap { it.first }).isEmpty()
            assertThat(whileCopying).isEqualTo(WaitingFiles.WAITING)
            assertThat(onceCopied).isEqualTo(WaitingFiles.READY)
        }

    @Test
    fun `does not save what it read of a file when it changed meanwhile`() =
        runTest {
            // Arrange (US-044 RN-10)
            val writes = recordWrites()
            val saf = musicWith(song("a"))
            saf.stampsNow = mapOf("content://doc/a" to FileStamp(sizeBytes = 200L, lastModifiedMs = 10L))

            // Act
            repository(saf, FakeId3DataSource(), scheduler = testScheduler)
                .synchronize(listOf(folder(1L, MUSIC_TREE)), ScanMode.INCREMENTAL)

            // Assert
            assertThat(writes.flatMap { it.first }).isEmpty()
        }

    @Test
    fun `waits for nothing when the file that was being copied is gone`() =
        runTest {
            // Arrange
            recordWrites()
            val saf = musicWith(song("a", lastModifiedMs = NOW_MS))
            val repository = repository(saf, FakeId3DataSource(), scheduler = testScheduler)
            repository.update(listOf(folder(1L, MUSIC_TREE)))
            saf.filesByTree = emptyMap()

            // Act
            val waiting = repository.waitingFiles()

            // Assert
            assertThat(waiting).isEqualTo(WaitingFiles.NONE)
        }

    @Test
    fun `waits for nothing when the file left out no longer has to be read`() =
        runTest {
            // Arrange - it was edited from Sonus meanwhile, so what is saved is already what it says
            recordWrites()
            val file = song("a", lastModifiedMs = NOW_MS)
            val repository = repository(musicWith(file), FakeId3DataSource(), scheduler = testScheduler)
            repository.update(listOf(folder(1L, MUSIC_TREE)))
            coEvery { synchronizer.knownFingerprints() } returns mapOf(file.uri to file.lastModifiedMs)

            // Act
            repository.update(listOf(folder(1L, MUSIC_TREE)))

            // Assert
            assertThat(repository.waitingFiles()).isEqualTo(WaitingFiles.NONE)
        }

    private companion object {
        const val NOW_MS = 1_000_000L
        const val MUSIC_TREE = "content://tree/music"
        const val CARD_TREE = "content://tree/card"
    }
}
