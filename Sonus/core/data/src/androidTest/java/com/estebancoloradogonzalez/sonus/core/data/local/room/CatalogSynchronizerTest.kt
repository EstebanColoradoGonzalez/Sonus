package com.estebancoloradogonzalez.sonus.core.data.local.room

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeStoreImpl
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ScannedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test of [CatalogSynchronizer] against an in-memory Room database. Covers the sentinel
 * resolution for absent metadata (AC9, Invariant 4), the orphan-dimension purge (§6.2), and the
 * write-side of the `INCREMENTAL` diff (US-008): a track discovered but not re-processed is preserved
 * while a track absent from the discovered set is purged (AC1/AC4), plus the [indexedFingerprints] map.
 */
@RunWith(AndroidJUnit4::class)
class CatalogSynchronizerTest {
    private lateinit var database: SonusDatabase
    private lateinit var synchronizer: CatalogSynchronizer
    private var sourceFolderId: Long = 0
    private val timeProvider = SettableTimeProvider()
    private val pendingTypes = PendingTypeStoreImpl(ApplicationProvider.getApplicationContext())

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            database = Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java).build()
            // Seed the dimension sentinels the migration/callback would create (§6.1).
            database.artistDao().insertIgnore(Artist(id = 1, name = ""))
            database.genreDao().insertIgnore(Genre(id = 1, name = ""))
            database.albumDao().insertIgnore(Album(id = 1, name = "", artistId = 1))
            sourceFolderId =
                database.sourceFolderDao().insert(
                    SourceFolder(treeUri = "content://tree/music", displayPath = "Music", dateAddedMs = 1L),
                )
            synchronizer =
                CatalogSynchronizer(
                    database = database,
                    artistDao = database.artistDao(),
                    genreDao = database.genreDao(),
                    albumDao = database.albumDao(),
                    trackDao = database.trackDao(),
                    playbackProgressDao = database.playbackProgressDao(),
                    timeProvider = timeProvider,
                    sessionPointerKeeper =
                        SessionPointerKeeper(
                            database.queueDao(),
                            database.playbackStateDao(),
                            database.playbackProgressDao(),
                        ),
                    pendingTypes = pendingTypes,
                )
        }

    @After
    fun tearDown() {
        database.close()
        pendingTypes.trackIds().forEach(pendingTypes::remove)
    }

    private fun scannedTrack(
        uri: String,
        artistName: String?,
        albumName: String?,
        genreName: String?,
        availability: TrackAvailability = TrackAvailability.AVAILABLE,
        fileLastModifiedMs: Long = 1L,
        contentType: ContentType = ContentType.UNKNOWN,
    ) = ScannedTrack(
        uri = uri,
        title = null,
        artistName = artistName,
        albumName = albumName,
        genreName = genreName,
        contentType = contentType,
        trackNumber = null,
        releaseYear = null,
        durationMs = 1_000L,
        hasEmbeddedArtwork = false,
        availability = availability,
        sourceFolderId = sourceFolderId,
        fileLastModifiedMs = fileLastModifiedMs,
    )

    /** The folder could be read whole, and those are its files. */
    private fun found(vararg uris: String) = listOf(FolderContent(sourceFolderId, uris.toSet()))

    /** A track of the library with the type [known], whose file now says [inFile]. */
    private suspend fun typeAfterReading(
        known: ContentType,
        inFile: ContentType,
        isPending: Boolean = false,
    ): ContentType? {
        val track = scannedTrack("content://doc/$known$inFile$isPending", null, null, null, contentType = known)
        synchronizer.sync(listOf(track), emptyList())
        val id = checkNotNull(database.trackDao().findByUri(track.uri)).id
        if (isPending) {
            pendingTypes.add(id)
        }
        synchronizer.sync(listOf(track.copy(contentType = inFile, fileLastModifiedMs = 2L)), emptyList())
        return database.trackDao().findById(id)?.contentType
    }

    @Test
    fun takesTheTypeOfTheFileOnlyWhenTheTrackHasNone() =
        runTest {
            // Arrange (US-046 RN-04)
            val music = ContentType.MUSIC
            val podcast = ContentType.PODCAST
            val unknown = ContentType.UNKNOWN

            // Act
            val undecided = typeAfterReading(known = unknown, inFile = podcast)
            val chosen = typeAfterReading(known = unknown, inFile = podcast, isPending = true)
            val other = typeAfterReading(known = music, inFile = podcast)
            val removed = typeAfterReading(known = music, inFile = unknown)

            // Assert
            assertThat(listOf(undecided, chosen, other, removed))
                .containsExactly(podcast, unknown, music, music)
                .inOrder()
        }

    @Test
    fun resolvesAbsentMetadataToSentinel() =
        runTest {
            // Arrange (AC9) — a track with no artist/album/genre tags
            val track = scannedTrack("content://doc/a", null, null, null)
            val summary = synchronizer.sync(listOf(track), found(track.uri))

            // Assert — resolved to the id = 1 sentinels, never inferred
            assertThat(summary.added).isEqualTo(1)
            assertThat(database.trackDao().findByUri("content://doc/a")).isNotNull()
            assertThat(database.artistDao().findIdByName("")).isEqualTo(1)
        }

    @Test
    fun keepsThePlaylistsWhenScanning() =
        runTest {
            // Arrange (US-032 Scenario 9)
            database.playlistDao().insert(PlaylistBuilder().build())
            val track = scannedTrack("content://doc/a", "Rock", "Album", "Pop")

            // Act - a track arrives and then goes
            synchronizer.sync(listOf(track), found(track.uri))
            synchronizer.sync(emptyList(), found())

            // Assert
            assertThat(database.playlistDao().observeAll().first().map { it.name }).containsExactly("Para correr")
        }

    @Test
    fun purgesOrphanDimensionsWhenTracksDisappear() =
        runTest {
            // Arrange — first scan creates the "Rock" artist through one track
            val track = scannedTrack("content://doc/a", "Rock", "Album", "Pop")
            synchronizer.sync(listOf(track), found(track.uri))
            assertThat(database.artistDao().findIdByName("Rock")).isNotNull()

            // Act — a scan with no files purges the track and its now-orphan dimensions (§6.2)
            val summary = synchronizer.sync(emptyList(), found())

            // Assert
            assertThat(summary.purged).isEqualTo(1)
            assertThat(summary.orphanDimsPurged).isEqualTo(3)
            assertThat(database.artistDao().findIdByName("Rock")).isNull()
            assertThat(database.artistDao().findIdByName("")).isEqualTo(1)
        }

    @Test
    fun reScanOnNonEmptyCatalogAddsPurgesAndCountsSummary() =
        runTest {
            // Arrange — first scan populates a non-empty catalog with two distinct dimension sets
            val a = scannedTrack("content://doc/a", "Rock", "AlbumR", "Pop")
            val b = scannedTrack("content://doc/b", "Jazz", "AlbumJ", "Smooth")
            synchronizer.sync(listOf(a, b), found(a.uri, b.uri))

            // Act — a re-scan where: 'a' remains, 'b' disappears (purge), a new 'c' with absent
            // metadata is added, and an undecodable 'd' is indexed as UNSUPPORTED (AC3/4/6/7/8/9/10)
            val c = scannedTrack("content://doc/c", null, null, null)
            val d = scannedTrack("content://doc/d", null, null, null, TrackAvailability.UNSUPPORTED)
            val summary = synchronizer.sync(listOf(a, c, d), found(a.uri, c.uri, d.uri))

            // Assert — deterministic counters and coherent catalog
            assertThat(summary.added).isEqualTo(2)
            assertThat(summary.purged).isEqualTo(1)
            assertThat(summary.unsupported).isEqualTo(1)
            assertThat(summary.orphanDimsPurged).isEqualTo(3)
            assertThat(database.trackDao().findByUri("content://doc/b")).isNull()
            assertThat(database.trackDao().findByUri("content://doc/c")).isNotNull()
            assertThat(database.artistDao().findIdByName("Jazz")).isNull()
            assertThat(database.artistDao().findIdByName("Rock")).isNotNull()
            // Absent metadata resolved to the sentinel, never inferred (Invariant 4)
            assertThat(database.artistDao().findIdByName("")).isEqualTo(1)
        }

    @Test
    fun preservesSkippedTrackWhilePurgingMissingAndInsertingNew() =
        runTest {
            // Arrange — a non-empty catalog with 'a' and 'b'
            val a = scannedTrack("content://doc/a", "Rock", "AlbumR", "Pop")
            val b = scannedTrack("content://doc/b", "Jazz", "AlbumJ", "Smooth")
            synchronizer.sync(listOf(a, b), found(a.uri, b.uri))

            // Act — INCREMENTAL write-side: 'a' was skipped upstream (still discovered, NOT processed),
            // 'b' disappeared (absent from discovered), 'c' is new (AC1 preserve / AC4 purge)
            val c = scannedTrack("content://doc/c", "Blues", "AlbumC", "Soul")
            val summary = synchronizer.sync(listOf(c), found(a.uri, c.uri))

            // Assert — 'a' survives untouched, 'b' purged, 'c' inserted
            assertThat(summary.added).isEqualTo(1)
            assertThat(summary.purged).isEqualTo(1)
            assertThat(database.trackDao().findByUri("content://doc/a")).isNotNull()
            assertThat(database.trackDao().findByUri("content://doc/b")).isNull()
            assertThat(database.trackDao().findByUri("content://doc/c")).isNotNull()
            assertThat(database.artistDao().findIdByName("Rock")).isNotNull()
            assertThat(database.artistDao().findIdByName("Jazz")).isNull()
        }

    @Test
    fun indexedFingerprintsReturnsPersistedUriMtimeMap() =
        runTest {
            // Arrange — two tracks persisted with distinct on-disk modification times
            val a = scannedTrack("content://doc/a", "Rock", "AlbumR", "Pop", fileLastModifiedMs = 10L)
            val b = scannedTrack("content://doc/b", "Jazz", "AlbumJ", "Smooth", fileLastModifiedMs = 20L)
            synchronizer.sync(listOf(a, b), found(a.uri, b.uri))

            // Act
            val fingerprints = synchronizer.indexedFingerprints()

            // Assert — the uri → mtime map that drives the INCREMENTAL skip
            assertThat(fingerprints).containsExactly("content://doc/a", 10L, "content://doc/b", 20L)
        }

    /** 'a', by "Rock", was added at 1_000 as a podcast and is now marked as [availability]. */
    private suspend fun markedTrack(availability: TrackAvailability): Track {
        val a = scannedTrack("content://doc/a", "Rock", "AlbumR", "Pop", fileLastModifiedMs = 10L).copy(title = "Song")
        synchronizer.sync(listOf(a), found(a.uri))
        val saved = checkNotNull(database.trackDao().findByUri(a.uri))
        val marked = saved.copy(contentType = ContentType.PODCAST, availability = availability)
        database.trackDao().update(marked)
        timeProvider.nowMs = 9_000L
        return marked
    }

    @Test
    fun leavesMarkedTracksWithoutFingerprint() =
        runTest {
            // Arrange
            markedTrack(TrackAvailability.UNSUPPORTED)

            // Act
            val fingerprints = synchronizer.indexedFingerprints()

            // Assert
            assertThat(fingerprints).isEmpty()
        }

    @Test
    fun recoversMarkedTrackKeepingItsIdentity() =
        runTest {
            // Arrange
            val marked = markedTrack(TrackAvailability.MISSING)
            val readAgain = scannedTrack(marked.uri, "Jazz", "AlbumJ", "Smooth", fileLastModifiedMs = 10L)

            // Act
            val summary = synchronizer.sync(listOf(readAgain), found(marked.uri))

            // Assert
            val recovered = checkNotNull(database.trackDao().findByUri(marked.uri))
            assertThat(summary.added).isEqualTo(0)
            assertThat(recovered.availability).isEqualTo(TrackAvailability.AVAILABLE)
            assertThat(recovered.id).isEqualTo(marked.id)
            assertThat(recovered.contentType).isEqualTo(ContentType.PODCAST)
            assertThat(recovered.dateAddedMs).isEqualTo(marked.dateAddedMs)
            assertThat(recovered.artistId).isEqualTo(database.artistDao().findIdByName("Jazz"))
        }

    @Test
    fun keepsMetadataWhenTheFileStillCannotBeRead() =
        runTest {
            // Arrange
            val marked = markedTrack(TrackAvailability.MISSING)
            val unreadable =
                scannedTrack(marked.uri, null, null, null, TrackAvailability.UNSUPPORTED, fileLastModifiedMs = 20L)

            // Act
            val summary = synchronizer.sync(listOf(unreadable), found(marked.uri))

            // Assert
            assertThat(summary.unsupported).isEqualTo(1)
            assertThat(database.trackDao().findByUri(marked.uri))
                .isEqualTo(marked.copy(availability = TrackAvailability.UNSUPPORTED, fileLastModifiedMs = 20L))
        }

    @Test
    fun appliesAnEditKeepingTheIdentityOfTheTrack() =
        runTest {
            // Arrange
            val before = scannedTrack("content://doc/a", "Old", "Album", null)
            synchronizer.sync(listOf(before), found(before.uri))
            val track = checkNotNull(database.trackDao().findByUri(before.uri))
            timeProvider.nowMs = 900L

            // Act
            val edited = scannedTrack(before.uri, "New", null, null, fileLastModifiedMs = 50L)
            val isApplied = synchronizer.applyEdit(track.id, edited, ContentType.PODCAST)

            // Assert
            val after = checkNotNull(database.trackDao().findById(track.id))
            assertThat(isApplied).isTrue()
            assertThat(after.contentType).isEqualTo(ContentType.PODCAST)
            assertThat(after.dateAddedMs).isEqualTo(track.dateAddedMs)
            assertThat(after.fileLastModifiedMs).isEqualTo(50L)
            assertThat(after.albumId).isEqualTo(1L)
            assertThat(database.artistDao().findIdByName("Old")).isNull()
        }

    @Test
    fun keepsTheChosenTypeWhenTheFileIsScannedAgain() =
        runTest {
            // Arrange
            val scanned = scannedTrack("content://doc/a", "Artist", null, null)
            synchronizer.sync(listOf(scanned), found(scanned.uri))
            val trackId = checkNotNull(database.trackDao().findByUri(scanned.uri)).id
            synchronizer.applyEdit(trackId, edited = null, ContentType.PODCAST)

            // Act
            synchronizer.sync(listOf(scanned.copy(fileLastModifiedMs = 9L)), found(scanned.uri))

            // Assert
            assertThat(database.trackDao().findById(trackId)?.contentType).isEqualTo(ContentType.PODCAST)
        }

    @Test
    fun forgetsTheListeningPointOnlyWhenTheTypeChanges() =
        runTest {
            // Arrange
            val scanned = scannedTrack("content://doc/a", "Artist", null, null)
            synchronizer.sync(listOf(scanned), found(scanned.uri))
            val trackId = checkNotNull(database.trackDao().findByUri(scanned.uri)).id
            synchronizer.applyEdit(trackId, edited = null, ContentType.PODCAST)
            database.playbackProgressDao().upsert(PlaybackProgress(trackId, positionMs = 30_000L))

            // Act
            synchronizer.applyEdit(trackId, scanned, ContentType.PODCAST)
            val kept = database.playbackProgressDao().positionMsFor(trackId)
            synchronizer.applyEdit(trackId, edited = null, ContentType.MUSIC)

            // Assert
            assertThat(kept).isNotNull()
            assertThat(database.playbackProgressDao().positionMsFor(trackId)).isNull()
        }

    @Test
    fun keepsTheTracksOfAFolderThatCouldNotBeRead() =
        runTest {
            // Arrange (US-044 RN-07)
            val track = scannedTrack("content://doc/a", "Rock", "Album", "Pop")
            synchronizer.sync(listOf(track), found(track.uri))

            // Act
            val summary = synchronizer.sync(emptyList(), wholeFolders = emptyList())

            // Assert
            assertThat(summary.purged).isEqualTo(0)
            assertThat(database.trackDao().findByUri(track.uri)).isNotNull()
        }

    @Test
    fun removesMoreTracksThanSqliteTakesAtOnce() =
        runTest {
            // Arrange (US-044 T3)
            val tracks = (1..2_500).map { scannedTrack("content://doc/$it", "Rock", "Album", "Pop") }
            synchronizer.sync(tracks, found(*tracks.map { it.uri }.toTypedArray()))

            // Act
            val summary = synchronizer.sync(emptyList(), found("content://doc/1"))

            // Assert
            assertThat(summary.purged).isEqualTo(2_499)
            assertThat(database.trackDao().locations().map { it.uri }).containsExactly("content://doc/1")
        }

    @Test
    fun knowsTheUnreadableTracksButNotTheMissingOnesForTheAutomaticUpdate() =
        runTest {
            // Arrange (US-044 RN-03)
            val marked = markedTrack(TrackAvailability.UNSUPPORTED)
            val whenUnsupported = synchronizer.knownFingerprints()

            // Act
            database.trackDao().update(marked.copy(availability = TrackAvailability.MISSING))
            val whenMissing = synchronizer.knownFingerprints()

            // Assert
            assertThat(whenUnsupported).containsExactly(marked.uri, 10L)
            assertThat(whenMissing).isEmpty()
        }

    private class SettableTimeProvider : TimeProvider {
        var nowMs = 1_000L

        override fun nowMs(): Long = nowMs
    }
}
