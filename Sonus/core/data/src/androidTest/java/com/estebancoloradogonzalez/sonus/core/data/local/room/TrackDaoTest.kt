package com.estebancoloradogonzalez.sonus.core.data.local.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.CATALOG_SENTINEL_SEED
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented DAO test against an in-memory Room database: marking a track that cannot be played (US-029). */
@RunWith(AndroidJUnit4::class)
class TrackDaoTest {
    private lateinit var database: SonusDatabase
    private lateinit var dao: TrackDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java)
                .addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) = CATALOG_SENTINEL_SEED.forEach(db::execSQL)
                    },
                ).build()
        dao = database.trackDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun marksATrackChangingOnlyItsAvailability() =
        runTest {
            // Arrange
            val track = savedTrack()

            // Act
            dao.updateAvailability(track.id, TrackAvailability.MISSING)

            // Assert
            assertThat(dao.findByUri(track.uri)).isEqualTo(track.copy(availability = TrackAvailability.MISSING))
        }

    @Test
    fun findsTheFileOfATrack() =
        runTest {
            // Arrange
            val track = savedTrack()

            // Act
            val uri = dao.findUriById(track.id)

            // Assert
            assertThat(uri).isEqualTo(track.uri)
        }

    private suspend fun savedTrack(): Track {
        val folderId = database.sourceFolderDao().insert(SOURCE_FOLDER)
        dao.insert(TRACK.copy(sourceFolderId = folderId))
        return checkNotNull(dao.findByUri(TRACK.uri))
    }

    private companion object {
        const val SENTINEL_ID = 1L
        val SOURCE_FOLDER = SourceFolder(treeUri = "content://tree/music", displayPath = "Music", dateAddedMs = 1)
        val TRACK =
            Track(
                uri = "content://doc/a",
                title = "Eterna Soledad",
                artistId = SENTINEL_ID,
                albumId = SENTINEL_ID,
                genreId = SENTINEL_ID,
                sourceFolderId = 0,
                contentType = ContentType.PODCAST,
                trackNumber = 3,
                releaseYear = 1994,
                durationMs = 260_000,
                hasEmbeddedArtwork = false,
                availability = TrackAvailability.AVAILABLE,
                fileLastModifiedMs = 10,
                dateAddedMs = 1_000,
            )
    }
}
