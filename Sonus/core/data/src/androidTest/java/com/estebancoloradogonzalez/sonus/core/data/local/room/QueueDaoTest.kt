package com.estebancoloradogonzalez.sonus.core.data.local.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.CATALOG_SENTINEL_SEED
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented DAO test against an in-memory Room database (coding-standards §5). Seeds the dimension
 * sentinels, a source folder and two tracks so `queue_item` FKs resolve, then verifies the queue is
 * read back in `playbackPosition` order (`[F-3]`) and that [QueueDao.clear] empties it (Escenario 7).
 */
@RunWith(AndroidJUnit4::class)
class QueueDaoTest {
    private lateinit var database: SonusDatabase
    private lateinit var dao: QueueDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java)
                .addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            CATALOG_SENTINEL_SEED.forEach(db::execSQL)
                            TRACK_SEED.forEach(db::execSQL)
                        }
                    },
                ).build()
        dao = database.queueDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun readsBackInPlaybackOrder() =
        runTest {
            dao.insertAll(
                listOf(
                    QueueItem(trackId = 1, originalPosition = 0, playbackPosition = 1),
                    QueueItem(trackId = 2, originalPosition = 1, playbackPosition = 0),
                ),
            )

            val ordered = dao.getAllByPlaybackOrder()

            assertThat(ordered.map { it.trackId }).containsExactly(2L, 1L).inOrder()
            assertThat(dao.count()).isEqualTo(2)
        }

    @Test
    fun reorderPlaybackSwapsPositionsKeepingTheOriginalOrder() =
        runTest {
            // Arrange
            dao.insertAll(
                listOf(
                    QueueItemBuilder().build(),
                    QueueItemBuilder().withTrackId(2).withPosition(1).build(),
                ),
            )
            val ids = dao.getAllByPlaybackOrder().map { it.id }

            // Act
            dao.reorderPlayback(ids.reversed())

            // Assert
            val ordered = dao.getAllByPlaybackOrder()
            assertThat(ordered.map { it.trackId }).containsExactly(2L, 1L).inOrder()
            assertThat(ordered.map { it.playbackPosition }).containsExactly(0, 1).inOrder()
            assertThat(ordered.map { it.originalPosition }).containsExactly(1, 0).inOrder()
        }

    @Test
    fun reorderPlaybackIgnoresTheItemsThatLeftTheQueue() =
        runTest {
            // Arrange
            dao.insertAll(listOf(QueueItemBuilder().build()))
            val id = dao.getAllByPlaybackOrder().single().id

            // Act
            dao.reorderPlayback(listOf(id + 1, id))

            // Assert
            assertThat(dao.getAllByPlaybackOrder().map { it.id }).containsExactly(id)
        }

    @Test
    fun clearEmptiesTheQueue() =
        runTest {
            dao.insertAll(listOf(QueueItem(trackId = 1, originalPosition = 0, playbackPosition = 0)))

            dao.clear()

            assertThat(dao.count()).isEqualTo(0)
        }

    private companion object {
        val TRACK_SEED: List<String> =
            listOf(
                "INSERT INTO `source_folder` (`id`, `treeUri`, `displayPath`, `dateAddedMs`) " +
                    "VALUES (1, 'content://tree/x', 'X', 0)",
                trackSeed(id = 1, uri = "content://track/1", trackNumber = 1),
                trackSeed(id = 2, uri = "content://track/2", trackNumber = 2),
            )

        private fun trackSeed(
            id: Long,
            uri: String,
            trackNumber: Int,
        ): String =
            "INSERT INTO `track` " +
                "(`id`, `uri`, `title`, `artistId`, `albumId`, `genreId`, `sourceFolderId`, " +
                "`contentType`, `trackNumber`, `releaseYear`, `durationMs`, `hasEmbeddedArtwork`, " +
                "`availability`, `fileLastModifiedMs`, `dateAddedMs`) " +
                "VALUES ($id, '$uri', 'T$id', 1, 1, 1, 1, 'MUSIC', $trackNumber, NULL, 1000, 0, " +
                "'AVAILABLE', 0, 0)"
    }
}
