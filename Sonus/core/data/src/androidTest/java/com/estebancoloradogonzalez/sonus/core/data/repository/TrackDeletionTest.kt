package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeStoreImpl
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.FolderContent
import com.estebancoloradogonzalez.sonus.core.data.local.room.SessionPointerKeeper
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.PLAYBACK_STATE_SINGLETON_SEED
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Taking the track of a deleted file out of an in-memory Room database (US-038). A is a podcast with a listening point,
 * the only one of its artist, album and genre, which B, C and D share.
 */
@RunWith(AndroidJUnit4::class)
class TrackDeletionTest {
    private lateinit var database: SonusDatabase
    private lateinit var synchronizer: CatalogSynchronizer
    private lateinit var playlists: PlaylistRepositoryImpl
    private lateinit var session: SessionRepositoryImpl
    private val ids = mutableMapOf<String, Long>()

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val seed =
                object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) =
                        PLAYBACK_STATE_SINGLETON_SEED.forEach(db::execSQL)
                }
            database = Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java).addCallback(seed).build()
            connect()
            listOf(1L to "", 2L to "Solo", 3L to "Shared").forEach { (id, name) ->
                database.artistDao().insertIgnore(Artist(id = id, name = name))
                database.genreDao().insertIgnore(Genre(id = id, name = name))
                database.albumDao().insertIgnore(Album(id = id, name = name, artistId = id))
            }
            val folder = SourceFolder(treeUri = "content://Rock", displayPath = "Rock", dateAddedMs = 1)
            val folderId = database.sourceFolderDao().insert(folder)
            listOf("A", "B", "C", "D").forEach { title ->
                val dimension = if (title == "A") 2L else 3L
                val type = if (title == "A") ContentType.PODCAST else ContentType.MUSIC
                val track =
                    TrackBuilder()
                        .withTitle(title)
                        .withArtistId(dimension)
                        .withAlbumId(dimension)
                        .withGenreId(dimension)
                        .withContentType(type)
                        .withSourceFolderId(folderId)
                        .build()
                ids[title] = database.trackDao().insert(track)
            }
            database.playbackProgressDao().upsert(PlaybackProgress(ids.getValue("A"), positionMs = 600_000))
        }

    private fun connect() {
        val keeper =
            SessionPointerKeeper(database.queueDao(), database.playbackStateDao(), database.playbackProgressDao())
        synchronizer =
            CatalogSynchronizer(
                database = database,
                artistDao = database.artistDao(),
                genreDao = database.genreDao(),
                albumDao = database.albumDao(),
                trackDao = database.trackDao(),
                playbackProgressDao = database.playbackProgressDao(),
                timeProvider = FixedTimeProvider,
                sessionPointerKeeper = keeper,
                pendingTypes = PendingTypeStoreImpl(ApplicationProvider.getApplicationContext()),
            )
        playlists = PlaylistRepositoryImpl(database, database.playlistDao(), database.trackDao())
        session =
            SessionRepositoryImpl(
                database,
                database.queueDao(),
                database.playbackStateDao(),
                database.playbackProgressDao(),
                database.activePlaybackDao(),
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun playlistOf(
        name: String,
        vararg titles: String,
    ): Long {
        val id = (playlists.create(name, createdAtMs = 1) as OperationResult.Success).data
        playlists.addTracks(id, titles.map(ids::getValue), updatedAtMs = 2)
        return id
    }

    private fun titleOf(trackId: Long): String = ids.entries.first { it.value == trackId }.key

    private suspend fun titles(playlistId: Long): List<String> =
        database.playlistDao().getTracks(playlistId).map { titleOf(it.trackId) }

    private suspend fun library(): List<String> =
        ids.filterValues { database.trackDao().findById(it) != null }.keys.toList()

    /** The queue plays those tracks, at one minute of the one at [index]. */
    private suspend fun play(
        index: Int,
        vararg titles: String,
    ) {
        val entries = titles.mapIndexed { position, title -> QueueEntry(ids.getValue(title), position, position) }
        session.replaceActiveQueue(entries, startPlaybackPosition = index, startPositionMs = 0)
        session.persistPause(positionMs = 60_000, podcastTrackId = null)
    }

    /** The saved queue, the current track and its position. */
    private suspend fun savedSession(): Triple<List<String>, String?, Long> {
        val saved = checkNotNull(session.savedSession())
        val current = saved.tracks.firstOrNull { it.queueItemId == saved.currentQueueItemId }
        return Triple(saved.tracks.map { titleOf(it.trackId) }, current?.let { titleOf(it.trackId) }, saved.positionMs)
    }

    private suspend fun remove(title: String) = synchronizer.remove(ids.getValue(title))

    /** A scan that finds only the files of those tracks, none of them changed. */
    private suspend fun scanFinding(vararg titles: String) =
        synchronizer.sync(processed = emptyList(), wholeFolders = listOf(contentOf(titles.toList())))

    private suspend fun contentOf(titles: List<String>) =
        FolderContent(
            folderId = database.trackDao().locations().first().sourceFolderId,
            uris = titles.map { "content://doc/$it" }.toSet(),
        )

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    @Test
    fun countsOnlyThePlaylistsThatHaveTheTrack() =
        runTest {
            // Arrange (QA-02)
            playlistOf("Ánimo", "D", "A", "B")
            playlistOf("Viajes", "A")
            playlistOf("Calma", "C")

            // Act
            val counts = listOf("A", "C").map { playlists.countWithTrack(ids.getValue(it)) }

            // Assert
            assertThat(counts).containsExactly(OperationResult.Success(2), OperationResult.Success(1)).inOrder()
        }

    @Test
    fun leavesEveryPlaylistAndKeepsTheOthersInOrderWhenATrackIsRemoved() =
        runTest {
            // Arrange (QA-04)
            val mood = playlistOf("Ánimo", "D", "A", "B")
            val trips = playlistOf("Viajes", "A")
            val calm = playlistOf("Calma", "C")

            // Act
            remove("A")

            // Assert
            assertThat(titles(mood)).containsExactly("D", "B").inOrder()
            assertThat(playlists.observeAll().first())
                .containsExactly(
                    PlaylistView(mood, "Ánimo", 2),
                    PlaylistView(trips, "Viajes", 0),
                    PlaylistView(calm, "Calma", 1),
                ).inOrder()
        }

    @Test
    fun removesItsDimensionsAndItsListeningPointWhenItWasTheOnlyOne() =
        runTest {
            // Arrange (QA-04)
            val names = listOf("Solo", "Shared")

            // Act
            remove("A")

            // Assert
            assertThat(names.map { database.artistDao().findIdByName(it) }).containsExactly(null, 3L).inOrder()
            assertThat(names.map { database.genreDao().findIdByName(it) }).containsExactly(null, 3L).inOrder()
            assertThat(listOf(database.albumDao().findId("Solo", 2), database.albumDao().findId("Shared", 3)))
                .containsExactly(null, 3L)
                .inOrder()
            assertThat(database.playbackProgressDao().positionMsFor(ids.getValue("A"))).isNull()
            assertThat(library()).containsExactly("B", "C", "D")
        }

    @Test
    fun keepsTheSessionWhereItWasWhenAnotherTrackIsRemoved() =
        runTest {
            // Arrange (QA-14)
            play(index = 1, "A", "B", "A", "C")

            // Act
            remove("A")

            // Assert
            assertThat(savedSession()).isEqualTo(Triple(listOf("B", "C"), "B", 60_000L))
        }

    @Test
    fun pointsAtTheStartOfTheNextTrackWhenTheCurrentOneIsRemoved() =
        runTest {
            // Arrange (QA-18)
            play(index = 1, "A", "B", "C")

            // Act
            remove("B")

            // Assert
            assertThat(savedSession()).isEqualTo(Triple(listOf("A", "C"), "C", 0L))
        }

    @Test
    fun changesNothingWhenItCannotBeSavedAndFinishesWhenItIsTriedAgain() =
        runTest {
            // Arrange (QA-13) - it fails at the end, once the track and its places are already deleted
            val mood = playlistOf("Ánimo", "D", "A", "B")
            play(index = 1, "B", "A")
            execute("CREATE TRIGGER block AFTER DELETE ON artist BEGIN SELECT RAISE(ABORT, 'full'); END")

            // Act
            val error = runCatching { remove("A") }.exceptionOrNull()
            val afterFailure = Triple(library(), titles(mood), savedSession())
            execute("DROP TRIGGER block")
            remove("A")

            // Assert
            assertThat(error).isInstanceOf(SQLiteException::class.java)
            assertThat(afterFailure)
                .isEqualTo(
                    Triple(
                        listOf("A", "B", "C", "D"),
                        listOf("D", "A", "B"),
                        Triple(listOf("B", "A"), "A", 60_000L),
                    ),
                )
            assertThat(library()).containsExactly("B", "C", "D")
        }

    @Test
    fun doesNotGetTheTrackBackWhenTheLibraryIsScanned() =
        runTest {
            // Arrange (QA-14)
            remove("A")

            // Act
            scanFinding("B", "C", "D")

            // Assert
            assertThat(library()).containsExactly("B", "C", "D")
        }

    @Test
    fun leavesWithTheNextScanWhenItsFileWasDeletedButTheLibraryWasNot() =
        runTest {
            // Arrange (QA-13, QA-19)
            val mood = playlistOf("Ánimo", "D", "A", "B")

            // Act - the file of A is no longer found
            scanFinding("B", "C", "D")

            // Assert
            assertThat(library()).containsExactly("B", "C", "D")
            assertThat(titles(mood)).containsExactly("D", "B").inOrder()
        }

    private object FixedTimeProvider : TimeProvider {
        override fun nowMs(): Long = 1L
    }
}
