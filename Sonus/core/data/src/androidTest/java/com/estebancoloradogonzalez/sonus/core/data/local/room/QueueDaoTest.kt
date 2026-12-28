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
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.artwork
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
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
            database.openHelper.writableDatabase.reorderPlayback(ids.reversed())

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
            database.openHelper.writableDatabase.reorderPlayback(listOf(id + 1, id))

            // Assert
            assertThat(dao.getAllByPlaybackOrder().map { it.id }).containsExactly(id)
        }

    @Test
    fun enqueuePlacesTheTrackInBothOrders() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()

            // Act
            val newId = dao.enqueue(2, ADDED_SECOND, listOf(ids[0], null, ids[1], ids[2]))

            // Assert
            val ordered = dao.getAllByPlaybackOrder()
            assertThat(ordered.map { it.id }).containsExactly(ids[2], ids[0], newId, ids[1]).inOrder()
            assertThat(ordered.map { it.playbackPosition }).containsExactly(0, 1, 2, 3).inOrder()
            assertThat(ordered.map { it.originalPosition }).containsExactly(3, 0, 1, 2).inOrder()
        }

    @Test
    fun enqueueLeavesNoGapsWhenSomeTracksLeftTheQueue() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()
            database.openHelper.writableDatabase.execSQL("DELETE FROM queue_item WHERE id = ${ids[0]}")

            // Act
            val newId = dao.enqueue(2, ADDED_SECOND, listOf(ids[0], null, ids[1], ids[2]))

            // Assert
            val ordered = dao.getAllByPlaybackOrder()
            assertThat(ordered.map { it.id }).containsExactly(ids[2], newId, ids[1]).inOrder()
            assertThat(ordered.map { it.playbackPosition }).containsExactly(0, 1, 2).inOrder()
            assertThat(ordered.map { it.originalPosition }).containsExactly(2, 0, 1).inOrder()
        }

    @Test
    fun enqueueWritesNothingWhenTheQueueWasReplaced() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()
            val before = dao.getAllByPlaybackOrder()

            // Act
            val newId = dao.enqueue(2, ADDED_SECOND, listOf(ids[0], null))

            // Assert
            assertThat(newId).isNull()
            assertThat(dao.getAllByPlaybackOrder()).isEqualTo(before)
        }

    @Test
    fun removeLeavesNoGapsInBothOrders() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()

            // Act
            val isRemoved = dao.remove(ids[0])

            // Assert
            val ordered = dao.getAllByPlaybackOrder()
            assertThat(isRemoved).isTrue()
            assertThat(ordered.map { it.id }).containsExactly(ids[2], ids[1]).inOrder()
            assertThat(ordered.map { it.playbackPosition }).containsExactly(0, 1).inOrder()
            assertThat(ordered.map { it.originalPosition }).containsExactly(1, 0).inOrder()
        }

    @Test
    fun removeWritesNothingWhenTheItemAlreadyLeftTheQueue() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()
            val before = dao.getAllByPlaybackOrder()

            // Act
            val isRemoved = dao.remove(ids.max() + 1)

            // Assert
            assertThat(isRemoved).isFalse()
            assertThat(dao.getAllByPlaybackOrder()).isEqualTo(before)
        }

    @Test
    fun reorderSavesBothOrdersWhenTheyDiffer() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()

            // Act
            dao.reorder(playbackIds = listOf(ids[0], ids[2], ids[1]), originalIds = listOf(ids[1], ids[0], ids[2]))

            // Assert
            val ordered = dao.getAllByPlaybackOrder()
            assertThat(ordered.map { it.id }).containsExactly(ids[0], ids[2], ids[1]).inOrder()
            assertThat(ordered.map { it.playbackPosition }).containsExactly(0, 1, 2).inOrder()
            assertThat(ordered.map { it.originalPosition }).containsExactly(1, 2, 0).inOrder()
        }

    @Test
    fun reorderLeavesNoGapsWhenSomeTracksLeftTheQueue() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()
            dao.delete(ids[0])

            // Act
            dao.reorder(playbackIds = listOf(ids[0], ids[1], ids[2]), originalIds = ids)

            // Assert
            val ordered = dao.getAllByPlaybackOrder()
            assertThat(ordered.map { it.id }).containsExactly(ids[1], ids[2]).inOrder()
            assertThat(ordered.map { it.playbackPosition }).containsExactly(0, 1).inOrder()
            assertThat(ordered.map { it.originalPosition }).containsExactly(0, 1).inOrder()
        }

    @Test
    fun reorderWritesNothingWhenTheQueueWasReplaced() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()
            val before = dao.getAllByPlaybackOrder()

            // Act
            dao.reorder(playbackIds = listOf(ids[1], ids[0]), originalIds = listOf(ids[0], ids[1]))

            // Assert
            assertThat(dao.getAllByPlaybackOrder()).isEqualTo(before)
        }

    @Test
    fun observeQueueTracksFollowsThePlaybackOrder() =
        runTest {
            // Arrange
            val ids = insertShuffledQueue()

            // Act
            val tracks = database.activePlaybackDao().observeQueueTracks().first()

            // Assert
            assertThat(tracks.map { it.queueItemId }).containsExactly(ids[2], ids[0], ids[1]).inOrder()
            assertThat(tracks.map { it.title }.distinct()).containsExactly("T1")
        }

    @Test
    fun observedTracksTellTheVersionOfTheirFile() =
        runTest {
            // Arrange (US-040 Scenarios 3 and 9)
            dao.insertAll(listOf(QueueItemBuilder().withPosition(0).build()))
            val track = checkNotNull(database.trackDao().findById(1))
            database.trackDao().update(track.copy(hasEmbeddedArtwork = true, fileLastModifiedMs = 50))

            // Act
            val place = database.activePlaybackDao().observeQueueTracks().first().single()
            val current = database.activePlaybackDao().observeTrackView(1).first()

            // Assert
            assertThat(place.artwork).isEqualTo(ArtworkSource(track.uri, 50))
            assertThat(current?.artwork).isEqualTo(place.artwork)
        }

    /** Three items that play third, first, second. Returns their ids in the original order. */
    private suspend fun insertShuffledQueue(): List<Long> {
        val ids = dao.insertAll(List(3) { QueueItemBuilder().withPosition(it).build() })
        database.openHelper.writableDatabase.reorderPlayback(listOf(ids[2], ids[0], ids[1]))
        return ids
    }

    @Test
    fun clearEmptiesTheQueue() =
        runTest {
            dao.insertAll(listOf(QueueItem(trackId = 1, originalPosition = 0, playbackPosition = 0)))

            dao.clear()

            assertThat(dao.count()).isEqualTo(0)
        }

    private companion object {
        /** After the first of three items that play third, first, second. */
        val ADDED_SECOND = QueueInsertion(index = 1, QueueOrder(listOf(3, 0, 1, 2)))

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
