package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.QueueItemBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.deleteExcept
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Deleting a playlist over an in-memory Room database (US-037): what goes with it and everything that stays. */
@RunWith(AndroidJUnit4::class)
class PlaylistDeletionTest {
    private lateinit var database: SonusDatabase
    private lateinit var repository: PlaylistRepositoryImpl
    private val ids = mutableMapOf<String, Long>()

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            database = Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java).build()
            repository = PlaylistRepositoryImpl(database, database.playlistDao(), database.trackDao())
            database.artistDao().insertIgnore(Artist(id = 1, name = ""))
            database.genreDao().insertIgnore(Genre(id = 1, name = ""))
            database.albumDao().insertIgnore(Album(id = 1, name = "", artistId = 1))
            val folder = SourceFolder(treeUri = "content://Rock", displayPath = "Rock", dateAddedMs = 1)
            val folderId = database.sourceFolderDao().insert(folder)
            listOf("A", "B", "C", "D").forEach { title ->
                val track = TrackBuilder().withTitle(title).withSourceFolderId(folderId).build()
                ids[title] = database.trackDao().insert(track)
            }
        }

    @After
    fun tearDown() {
        database.close()
    }

    /** A playlist with the tracks of those titles, in that order. */
    private suspend fun playlistOf(
        name: String,
        vararg titles: String,
    ): Long {
        val id = (repository.create(name, createdAtMs = 1) as OperationResult.Success).data
        repository.addTracks(id, titles.map(ids::getValue), updatedAtMs = 2)
        return id
    }

    /** Titles of the tracks of the playlist, in order. */
    private suspend fun titles(playlistId: Long): List<String> {
        val titlesById = ids.entries.associate { (title, id) -> id to title }
        return database.playlistDao().getTracks(playlistId).map { titlesById.getValue(it.trackId) }
    }

    private suspend fun playlists(): List<PlaylistView> = repository.observeAll().first()

    private suspend fun library() = ids.values.map { database.trackDao().findById(it) }

    /** How many tracks all the playlists have, also the ones of a playlist that no longer exists. */
    private fun placeCount(): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM playlist_track").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    @Test
    fun deletesThePlaylistAndItsPlacesWhenItsTracksAreInOthers() =
        runTest {
            // Arrange (QA-01, QA-04, QA-09)
            val mood = playlistOf("Ánimo", "D", "B")
            val running = playlistOf("Para correr", "A", "B", "C")
            val trips = playlistOf("Viajes", "A")

            // Act
            val result = repository.delete(running)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(playlists())
                .containsExactly(PlaylistView(mood, "Ánimo", 2), PlaylistView(trips, "Viajes", 1))
                .inOrder()
            assertThat(titles(mood)).containsExactly("D", "B").inOrder()
            assertThat(titles(trips)).containsExactly("A")
            assertThat(placeCount()).isEqualTo(3)
        }

    @Test
    fun keepsTheLibraryAndTheResumePointWhenAPlaylistIsDeleted() =
        runTest {
            // Arrange (QA-04)
            val running = playlistOf("Para correr", "A", "B")
            database.playbackProgressDao().upsert(PlaybackProgress(ids.getValue("A"), positionMs = 600_000))
            val before = library()

            // Act
            repository.delete(running)

            // Assert
            assertThat(library()).isEqualTo(before)
            assertThat(database.playbackProgressDao().positionMsFor(ids.getValue("A"))).isEqualTo(600_000)
        }

    @Test
    fun keepsTheQueueAndTheSessionWhenThePlaylistThatPlaysIsDeleted() =
        runTest {
            // Arrange (QA-05)
            val running = playlistOf("Para correr", "A", "B", "C")
            val queueIds =
                database.queueDao().insertAll(
                    listOf("A", "B", "C").mapIndexed { position, title ->
                        QueueItemBuilder().withTrackId(ids.getValue(title)).withPosition(position).build()
                    },
                )
            execute(
                "INSERT INTO playback_state " +
                    "(id, currentQueueItemId, positionMs, repeatMode, shuffleEnabled, resumeStatus) " +
                    "VALUES (1, ${queueIds[1]}, 5000, 'ALL', 1, 'PAUSED')",
            )
            val queue = database.queueDao().getAllByPlaybackOrder()
            val session = checkNotNull(database.playbackStateDao().get())

            // Act
            repository.delete(running)

            // Assert
            assertThat(queue).hasSize(3)
            assertThat(database.queueDao().getAllByPlaybackOrder()).isEqualTo(queue)
            assertThat(database.playbackStateDao().get()).isEqualTo(session)
        }

    @Test
    fun leavesNoPlaylistsAndCanCreateAnotherWhenTheOnlyOneIsDeleted() =
        runTest {
            // Arrange (QA-06)
            val trips = playlistOf("Viajes", "A")

            // Act
            repository.delete(trips)
            val afterDeleting = playlists()
            val other = playlistOf("Otra")

            // Assert
            assertThat(afterDeleting).isEmpty()
            assertThat(playlists()).containsExactly(PlaylistView(other, "Otra", 0))
        }

    @Test
    fun deletesOnlyTheChosenOneWhenTheNameIsRepeated() =
        runTest {
            // Arrange (QA-07)
            val short = playlistOf("Viajes", "A")
            val long = playlistOf("Viajes", "B", "C")

            // Act
            repository.delete(short)

            // Assert
            assertThat(playlists()).containsExactly(PlaylistView(long, "Viajes", 2))
            assertThat(titles(long)).containsExactly("B", "C").inOrder()
        }

    @Test
    fun keepsThePlaylistAndItsOrderWhenDeletingItCannotBeSaved() =
        runTest {
            // Arrange (QA-08) - it fails once its places are already deleted
            val running = playlistOf("Para correr", "C", "A", "B")
            execute("CREATE TRIGGER block AFTER DELETE ON playlist BEGIN SELECT RAISE(ABORT, 'full'); END")

            // Act
            val failed = repository.delete(running)
            val afterFailure = titles(running)
            execute("DROP TRIGGER block")
            val retried = repository.delete(running)

            // Assert
            assertThat(listOf(failed, retried))
                .containsExactly(OperationResult.Failure(DomainError.StorageIo), OperationResult.Success(Unit))
                .inOrder()
            assertThat(afterFailure).containsExactly("C", "A", "B").inOrder()
            assertThat(playlists()).isEmpty()
        }

    @Test
    fun doesNotGetThePlaylistBackWhenTheLibraryIsScanned() =
        runTest {
            // Arrange (QA-09)
            val running = playlistOf("Para correr", "A", "B")
            repository.delete(running)

            // Act - every file is still there
            database.trackDao().deleteExcept(ids.keys.map { "content://doc/$it" })

            // Assert
            assertThat(playlists()).isEmpty()
            assertThat(placeCount()).isEqualTo(0)
        }

    @Test
    fun changesNothingWhenThePlaylistNoLongerExists() =
        runTest {
            // Arrange (QA-11)
            val trips = playlistOf("Viajes", "A")
            val running = playlistOf("Para correr", "B")
            repository.delete(running)

            // Act
            val result = repository.delete(running)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("playlist", running)))
            assertThat(playlists()).containsExactly(PlaylistView(trips, "Viajes", 1))
        }
}
