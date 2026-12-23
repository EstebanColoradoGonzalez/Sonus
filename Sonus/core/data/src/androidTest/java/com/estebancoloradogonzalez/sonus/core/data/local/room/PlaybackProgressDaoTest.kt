package com.estebancoloradogonzalez.sonus.core.data.local.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.CATALOG_SENTINEL_SEED
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented DAO test against an in-memory Room database (coding-standards §5). Seeds a PODCAST
 * track with a resume marker and verifies the marker is read back, while a track without one yields
 * `null` (US-013 Escenario 6, `[F-11]`).
 */
@RunWith(AndroidJUnit4::class)
class PlaybackProgressDaoTest {
    private lateinit var database: SonusDatabase
    private lateinit var dao: PlaybackProgressDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java)
                .addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            CATALOG_SENTINEL_SEED.forEach(db::execSQL)
                            SEED.forEach(db::execSQL)
                        }
                    },
                ).build()
        dao = database.playbackProgressDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun returnsTheMarkerForTrackWithProgress() =
        runTest {
            assertThat(dao.positionMsFor(trackId = 1)).isEqualTo(42_000L)
        }

    @Test
    fun returnsNullForTrackWithoutMarker() =
        runTest {
            assertThat(dao.positionMsFor(trackId = 2)).isNull()
        }

    @Test
    fun upsertInsertsMarkerForTrackWithoutOne() =
        runTest {
            dao.upsert(PlaybackProgress(trackId = 2, positionMs = 15_000))

            assertThat(dao.positionMsFor(trackId = 2)).isEqualTo(15_000L)
        }

    @Test
    fun upsertReplacesTheExistingMarker() =
        runTest {
            dao.upsert(PlaybackProgress(trackId = 1, positionMs = 99_000))

            assertThat(dao.positionMsFor(trackId = 1)).isEqualTo(99_000L)
        }

    @Test
    fun forgetsOnlyTheMarkerOfItsTrackWhenItIsDeleted() =
        runTest {
            // Arrange
            dao.upsert(PlaybackProgress(trackId = 2, positionMs = 15_000))

            // Act
            dao.delete(trackId = 1)

            // Assert
            assertThat(dao.positionMsFor(trackId = 1)).isNull()
            assertThat(dao.positionMsFor(trackId = 2)).isEqualTo(15_000L)
        }

    @Test
    fun forgetsTheMarkerWhenItsTrackLeavesTheLibrary() =
        runTest {
            // Act
            database.openHelper.writableDatabase.execSQL("DELETE FROM `track` WHERE `id` = 1")

            // Assert
            assertThat(dao.positionMsFor(trackId = 1)).isNull()
        }

    @Test
    fun emitsOnlyThePodcastsWhenOtherTracksHaveMarkers() =
        runTest {
            // Arrange
            dao.upsert(PlaybackProgress(trackId = 2, positionMs = 15_000))

            // Act
            val markers = database.activePlaybackDao().observeListeningPoints().first()

            // Assert
            assertThat(markers).containsExactly(ResumeMarker(trackId = 1, positionMs = 42_000))
        }

    private companion object {
        val SEED: List<String> =
            listOf(
                "INSERT INTO `source_folder` (`id`, `treeUri`, `displayPath`, `dateAddedMs`) " +
                    "VALUES (1, 'content://tree/x', 'X', 0)",
                "INSERT INTO `track` " +
                    "(`id`, `uri`, `title`, `artistId`, `albumId`, `genreId`, `sourceFolderId`, " +
                    "`contentType`, `trackNumber`, `releaseYear`, `durationMs`, `hasEmbeddedArtwork`, " +
                    "`availability`, `fileLastModifiedMs`, `dateAddedMs`) " +
                    "VALUES (1, 'content://track/1', 'Ep', 1, 1, 1, 1, 'PODCAST', NULL, NULL, 60000, 0, " +
                    "'AVAILABLE', 0, 0)",
                "INSERT INTO `track` " +
                    "(`id`, `uri`, `title`, `artistId`, `albumId`, `genreId`, `sourceFolderId`, " +
                    "`contentType`, `trackNumber`, `releaseYear`, `durationMs`, `hasEmbeddedArtwork`, " +
                    "`availability`, `fileLastModifiedMs`, `dateAddedMs`) " +
                    "VALUES (2, 'content://track/2', 'Song', 1, 1, 1, 1, 'MUSIC', NULL, NULL, 60000, 0, " +
                    "'AVAILABLE', 0, 0)",
                "INSERT INTO `playback_progress` (`trackId`, `positionMs`) VALUES (1, 42000)",
            )
    }
}
