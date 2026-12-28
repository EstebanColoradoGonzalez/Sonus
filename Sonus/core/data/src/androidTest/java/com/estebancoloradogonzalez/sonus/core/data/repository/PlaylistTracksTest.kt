package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.deleteExcept
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The tracks of the playlists over an in-memory Room database (US-034 to US-036): how they are added, seen,
 * played, moved, removed and lost. The library is the one of `qa.md`: A and B in the folder "Rock"; C and D in "Pop".
 */
@RunWith(AndroidJUnit4::class)
class PlaylistTracksTest {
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
            database.artistDao().insertIgnore(Artist(id = ZETA, name = "Zeta"))
            database.genreDao().insertIgnore(Genre(id = 1, name = ""))
            database.albumDao().insertIgnore(Album(id = 1, name = "", artistId = 1))
            listOf("Rock", "Pop").forEach {
                addFolder(it)
            }
            addToLibrary(TrackBuilder().withTitle("A").withSourceFolderId(ROCK))
            addToLibrary(TrackBuilder().withTitle("B").withSourceFolderId(ROCK).withArtistId(ZETA))
            addToLibrary(TrackBuilder().withTitle("C").withSourceFolderId(POP).withArtistId(ZETA))
            addToLibrary(TrackBuilder().withTitle("D").withSourceFolderId(POP).withArtistId(ZETA))
        }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun addFolder(name: String): Long =
        database.sourceFolderDao().insert(
            SourceFolder(treeUri = "content://$name", displayPath = name, dateAddedMs = 1),
        )

    private suspend fun addToLibrary(builder: TrackBuilder) {
        val track = builder.build()
        ids[track.title!!] = database.trackDao().insert(track)
    }

    /** A playlist with the tracks of those titles, in that order. */
    private suspend fun playlistOf(vararg titles: String): Long {
        val id = (repository.create("Para correr", createdAtMs = 1) as OperationResult.Success).data
        titles.forEach { add(it, id) }
        return id
    }

    private suspend fun add(
        title: String,
        playlistId: Long,
    ) = repository.addTracks(playlistId, listOf(ids.getValue(title)), updatedAtMs = 2)

    private suspend fun remove(
        title: String,
        playlistId: Long,
    ) = repository.removeTrack(playlistId, ids.getValue(title), updatedAtMs = 3)

    /** Leaves the tracks that are seen as [titles], where only [moved] has another place. */
    private suspend fun move(
        moved: String,
        titles: String,
        playlistId: Long,
    ) = repository.reorder(playlistId, titles.map { ids.getValue("$it") }, ids.getValue(moved), updatedAtMs = 4)

    private suspend fun places(playlistId: Long): List<Int> =
        database.playlistDao().getTracks(playlistId).map { it.position }

    /** When the playlist last changed. */
    private fun date(playlistId: Long): Long =
        database.openHelper.readableDatabase
            .query("SELECT updatedAtMs FROM playlist WHERE id = $playlistId")
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getLong(0)
            }

    private suspend fun titles(
        playlistId: Long,
        textFilter: String? = null,
    ): List<String?> =
        CatalogBrowseRepositoryImpl(database.catalogBrowseDao())
            .browse(BrowseQuery(playlistId = playlistId, textFilter = textFilter, sort = TrackSort.TITLE_DESC))
            .first()
            .map { it.title }

    private suspend fun queue(playlistId: Long) =
        QueueSourceResolverImpl(database.queueSourceDao()).resolve(PlaybackSource.PlaylistRef(playlistId))

    private suspend fun counts(): List<Int> = repository.observeAll().first().map { it.trackCount }

    private suspend fun mark(
        title: String,
        availability: TrackAvailability,
    ) = database.trackDao().updateAvailability(ids.getValue(title), availability)

    @Test
    fun keepsTheOrderOfAdditionWhenTheTypesDifferAndTheSortIsAnother() =
        runTest {
            // Arrange (QA-01, QA-09)
            addToLibrary(TrackBuilder().withTitle("P").withContentType(ContentType.PODCAST))
            addToLibrary(TrackBuilder().withTitle("S").withContentType(ContentType.UNKNOWN))
            val playlist = playlistOf("C", "A", "B")

            // Act
            val results = listOf("D", "P", "S").map { add(it, playlist) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(1))
            assertThat(titles(playlist)).containsExactly("C", "A", "B", "D", "P", "S").inOrder()
        }

    @Test
    fun keepsTheTrackOnceAndInItsPlaceWhenItIsAddedAgain() =
        runTest {
            // Arrange (QA-02)
            val playlist = playlistOf("C", "A", "B")
            val other = playlistOf()

            // Act
            val results = listOf(add("C", playlist), add("C", other))

            // Assert
            assertThat(results).containsExactly(OperationResult.Success(0), OperationResult.Success(1)).inOrder()
            assertThat(titles(playlist)).containsExactly("C", "A", "B").inOrder()
        }

    @Test
    fun createsEachPlaylistWithItsTrackWhenTheNameIsRepeated() =
        runTest {
            // Arrange (QA-03)
            val tracks = listOf("D", "B")

            // Act
            val created = tracks.map { repository.create("Viajes", createdAtMs = 1, firstTrackId = ids.getValue(it)) }

            // Assert
            val playlists = created.map { (it as OperationResult.Success).data }
            assertThat(playlists.map { titles(it) }).containsExactly(listOf("D"), listOf("B")).inOrder()
        }

    @Test
    fun leavesNothingBehindWhenTheTrackCannotBeSaved() =
        runTest {
            // Arrange (QA-06, QA-07) - the playlist can be written, but not its track
            val playlist = playlistOf("C")
            val block = "BEFORE INSERT ON playlist_track BEGIN SELECT RAISE(ABORT, 'full'); END"
            database.openHelper.writableDatabase.execSQL("CREATE TRIGGER block $block")

            // Act
            val added = add("D", playlist)
            val created = repository.create("Viajes", createdAtMs = 1, firstTrackId = ids.getValue("D"))

            // Assert
            assertThat(listOf(added, created).distinct())
                .containsExactly(OperationResult.Failure(DomainError.StorageIo))
            assertThat(counts()).containsExactly(1)
        }

    @Test
    fun createsNothingWhenTheTrackIsNotInTheLibrary() =
        runTest {
            // Arrange (QA-08)
            mark("D", TrackAvailability.MISSING)

            // Act
            val results = listOf(99L, ids.getValue("D")).map { repository.create("Viajes", 1, firstTrackId = it) }

            // Assert
            assertThat(results.filterIsInstance<OperationResult.Failure>()).hasSize(2)
            assertThat(counts()).isEmpty()
        }

    @Test
    fun leavesOutOfTheCountOnlyTheTracksNotFoundWhenSomeCannotBePlayed() =
        runTest {
            // Arrange (QA-21, QA-24)
            val playlist = playlistOf("A", "D")
            val onlyMissing = playlistOf("A")
            mark("D", TrackAvailability.UNSUPPORTED)

            // Act
            val before = counts()
            mark("A", TrackAvailability.MISSING)
            val after = counts()

            // Assert
            assertThat(before + after).containsExactly(2, 1, 1, 0).inOrder()
            assertThat(titles(playlist)).containsExactly("D")
            assertThat(titles(onlyMissing)).isEmpty()
        }

    @Test
    fun findsOnlyTheTracksOfThePlaylistInItsOrderWhenSearching() =
        runTest {
            // Arrange (QA-15)
            val playlist = playlistOf("C", "A", "B")

            // Act
            val found = listOf("zeta", "xyz").map { titles(playlist, textFilter = it) }

            // Assert
            assertThat(found).containsExactly(listOf("C", "B"), emptyList<String>()).inOrder()
        }

    @Test
    fun queuesTheWholePlaylistInItsOrderWhenSomeTracksCannotBePlayed() =
        runTest {
            // Arrange (QA-11, QA-12)
            val playlist = playlistOf("C", "A", "B", "D")
            mark("A", TrackAvailability.UNSUPPORTED)
            mark("D", TrackAvailability.MISSING)

            // Act
            val queue = queue(playlist)

            // Assert
            assertThat(queue.map { it.trackId })
                .containsExactlyElementsIn(listOf("C", "A", "B").map(ids::getValue))
                .inOrder()
            assertThat(queue[1].availability).isEqualTo(TrackAvailability.UNSUPPORTED)
        }

    @Test
    fun losesThePurgedTrackAndKeepsTheOrderWhenOthersAreAddedLater() =
        runTest {
            // Arrange (QA-16)
            val playlist = playlistOf("C", "A", "B")
            val onlyA = playlistOf("A")

            // Act - a scan no longer finds its file
            database.trackDao().deleteExcept(listOf("B", "C", "D").map { "content://doc/$it" })
            add("D", playlist)

            // Assert
            assertThat(titles(playlist)).containsExactly("C", "B", "D").inOrder()
            assertThat(queue(playlist).map { it.trackId })
                .containsExactlyElementsIn(listOf("C", "B", "D").map(ids::getValue))
                .inOrder()
            assertThat(titles(onlyA)).isEmpty()
            assertThat(counts()).containsExactly(3, 0).inOrder()
        }

    @Test
    fun doesNotGetTheTracksBackWhenTheirFolderIsRemovedAndAddedAgain() =
        runTest {
            // Arrange (QA-17)
            val playlist = playlistOf("C", "A", "B")

            // Act
            database.sourceFolderDao().deleteById(ROCK)
            val folder = addFolder("Rock")
            listOf("A", "B").forEach { addToLibrary(TrackBuilder().withTitle(it).withSourceFolderId(folder)) }

            // Assert
            assertThat(titles(playlist)).containsExactly("C")
        }

    @Test
    fun countsEachPlaylistOnceWhenItHasManyTracksOfTheFolder() =
        runTest {
            // Arrange (QA-18, QA-24)
            playlistOf("C", "A", "B")
            playlistOf("A")

            // Act
            val before = listOf(ROCK, POP, 99L).map { repository.countWithTracksUnder(it) }
            mark("A", TrackAvailability.MISSING)
            val withoutA = repository.countWithTracksUnder(ROCK)

            // Assert
            assertThat(before).containsExactly(2, 1, 0).inOrder()
            assertThat(withoutA).isEqualTo(1)
        }

    @Test
    fun keepsItsTracksWhenItIsRenamedOrATrackIsEdited() =
        runTest {
            // Arrange (QA-19)
            val playlist = playlistOf("C", "A", "B")
            val track = database.trackDao().findById(ids.getValue("A"))!!

            // Act
            repository.rename(playlist, "Gimnasio", updatedAtMs = 3)
            database.trackDao().update(track.copy(title = "Z"))

            // Assert
            assertThat(titles(playlist)).containsExactly("C", "Z", "B").inOrder()
        }

    @Test
    fun keepsTheOrderOfTheOthersWhenTheFirstTheMiddleOrTheLastIsRemoved() =
        runTest {
            // Arrange (US-035 QA-01)
            val playlists = listOf("B", "A", "C").associateWith { playlistOf("A", "B", "C") }

            // Act
            val results = playlists.map { (title, playlist) -> remove(title, playlist) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(true))
            assertThat(playlists.values.map { titles(it) })
                .containsExactly(listOf("A", "C"), listOf("B", "C"), listOf("A", "B"))
                .inOrder()
            assertThat(counts()).containsExactly(2, 2, 2)
        }

    @Test
    fun keepsThePlaylistWhenItsOnlyTrackIsRemoved() =
        runTest {
            // Arrange (US-035 QA-02)
            val playlist = playlistOf("A")

            // Act
            remove("A", playlist)

            // Assert
            assertThat(titles(playlist)).isEmpty()
            assertThat(counts()).containsExactly(0)
        }

    @Test
    fun removesTheTrackWhenItCannotBePlayedOrWasNotFound() =
        runTest {
            // Arrange (US-035 QA-03, QA-12)
            val playlist = playlistOf("A", "B", "C")
            mark("A", TrackAvailability.UNSUPPORTED)
            mark("B", TrackAvailability.MISSING)

            // Act
            val results = listOf("A", "B").map { remove(it, playlist) }
            mark("B", TrackAvailability.AVAILABLE)

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(true))
            assertThat(titles(playlist)).containsExactly("C")
        }

    @Test
    fun keepsTheTrackInTheLibraryAndInOtherPlaylistsWhenItIsRemovedFromOne() =
        runTest {
            // Arrange (US-035 QA-06)
            val playlist = playlistOf("A", "B", "C")
            val other = playlistOf("D", "B")
            val before = database.trackDao().findById(ids.getValue("B"))

            // Act
            remove("B", playlist)

            // Assert
            assertThat(titles(other)).containsExactly("D", "B").inOrder()
            assertThat(database.trackDao().findById(ids.getValue("B"))).isEqualTo(before)
        }

    @Test
    fun queuesOnlyTheTracksLeftWhenThePlaylistIsPlayedAgain() =
        runTest {
            // Arrange (US-035 QA-07)
            val playlist = playlistOf("A", "B", "C")

            // Act
            remove("B", playlist)

            // Assert
            assertThat(queue(playlist).map { it.trackId })
                .containsExactly(ids.getValue("A"), ids.getValue("C"))
                .inOrder()
        }

    @Test
    fun keepsTheTrackWhenItsRemovalCannotBeSaved() =
        runTest {
            // Arrange (US-035 QA-08) - the track can be taken out, but the date cannot be written
            val playlist = playlistOf("A", "B", "C")
            val block = "BEFORE UPDATE ON playlist BEGIN SELECT RAISE(ABORT, 'full'); END"
            database.openHelper.writableDatabase.execSQL("CREATE TRIGGER block $block")

            // Act
            val failed = remove("B", playlist)
            val afterFailure = titles(playlist)
            database.openHelper.writableDatabase.execSQL("DROP TRIGGER block")
            val retried = remove("B", playlist)

            // Assert
            assertThat(listOf(failed, retried))
                .containsExactly(OperationResult.Failure(DomainError.StorageIo), OperationResult.Success(true))
                .inOrder()
            assertThat(afterFailure).containsExactly("A", "B", "C").inOrder()
            assertThat(titles(playlist)).containsExactly("A", "C").inOrder()
        }

    @Test
    fun keepsTheTrackOutWhenTheLibraryIsScanned() =
        runTest {
            // Arrange (US-035 QA-09)
            val playlist = playlistOf("A", "B", "C")
            remove("B", playlist)

            // Act - every file is still there
            database.trackDao().deleteExcept(listOf("A", "B", "C", "D").map { "content://doc/$it" })

            // Assert
            assertThat(titles(playlist)).containsExactly("A", "C").inOrder()
        }

    @Test
    fun putsTheTrackAtTheEndWhenItIsAddedAfterRemovingIt() =
        runTest {
            // Arrange (US-035 QA-10)
            val playlist = playlistOf("A", "B", "C")

            // Act
            remove("A", playlist)
            val added = add("A", playlist)
            val withA = titles(playlist)
            remove("C", playlist)
            add("D", playlist)

            // Assert
            assertThat(added).isEqualTo(OperationResult.Success(1))
            assertThat(withA).containsExactly("B", "C", "A").inOrder()
            assertThat(titles(playlist)).containsExactly("B", "A", "D").inOrder()
        }

    @Test
    fun changesNothingWhenTheTrackIsNoLongerInThePlaylist() =
        runTest {
            // Arrange (US-035 QA-11) - B is removed twice, and a scan no longer finds the file of D
            val playlist = playlistOf("A", "B", "C", "D")
            database.trackDao().deleteExcept(listOf("A", "B", "C").map { "content://doc/$it" })

            // Act
            val results = listOf("B", "B", "D").map { remove(it, playlist) }

            // Assert
            assertThat(results)
                .containsExactly(
                    OperationResult.Success(true),
                    OperationResult.Success(false),
                    OperationResult.Success(false),
                ).inOrder()
            assertThat(titles(playlist)).containsExactly("A", "C").inOrder()
        }

    @Test
    fun keepsTheOrderOfTheOthersWhenATrackIsMoved() =
        runTest {
            // Arrange (US-036 QA-01)
            val moves = listOf("D" to "DABC", "A" to "BCDA", "B" to "ACBD")
            val playlists = moves.map { playlistOf("A", "B", "C", "D") }

            // Act
            val results = moves.zip(playlists).map { (move, playlist) -> move(move.first, move.second, playlist) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(Unit))
            assertThat(playlists.map { titles(it).joinToString("") })
                .containsExactly("DABC", "BCDA", "ACBD")
                .inOrder()
        }

    @Test
    fun movesTheTrackAndAroundItWhenItCannotBePlayed() =
        runTest {
            // Arrange (US-036 QA-02)
            val playlist = playlistOf("A", "B", "C", "D")
            mark("B", TrackAvailability.UNSUPPORTED)

            // Act
            move("B", "ACDB", playlist)
            val withBLast = titles(playlist)
            move("A", "CDBA", playlist)

            // Assert
            assertThat(withBLast).containsExactly("A", "C", "D", "B").inOrder()
            assertThat(titles(playlist)).containsExactly("C", "D", "B", "A").inOrder()
            assertThat(database.trackDao().findById(ids.getValue("B"))!!.availability)
                .isEqualTo(TrackAvailability.UNSUPPORTED)
        }

    @Test
    fun keepsTheDateWhenTheTrackIsLeftInItsPlace() =
        runTest {
            // Arrange (US-036 QA-04)
            val playlist = playlistOf("A", "B", "C", "D")

            // Act
            val result = move("B", "ABCD", playlist)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(date(playlist)).isEqualTo(2)
        }

    @Test
    fun queuesTheNewOrderWhenThePlaylistIsPlayedAgain() =
        runTest {
            // Arrange (US-036 QA-06)
            val playlist = playlistOf("A", "B", "C", "D")

            // Act
            move("B", "ACDB", playlist)

            // Assert
            assertThat(queue(playlist).map { it.trackId })
                .containsExactlyElementsIn(listOf("A", "C", "D", "B").map(ids::getValue))
                .inOrder()
        }

    @Test
    fun keepsTheOrderWhenTheMoveCannotBeSaved() =
        runTest {
            // Arrange (US-036 QA-07) - the positions can be written, but not the date
            val playlist = playlistOf("A", "B", "C", "D")
            val block = "BEFORE UPDATE ON playlist BEGIN SELECT RAISE(ABORT, 'full'); END"
            database.openHelper.writableDatabase.execSQL("CREATE TRIGGER block $block")

            // Act
            val failed = move("D", "DABC", playlist)
            val afterFailure = titles(playlist)
            database.openHelper.writableDatabase.execSQL("DROP TRIGGER block")
            val retried = move("D", "DABC", playlist)

            // Assert
            assertThat(listOf(failed, retried))
                .containsExactly(OperationResult.Failure(DomainError.StorageIo), OperationResult.Success(Unit))
                .inOrder()
            assertThat(afterFailure).containsExactly("A", "B", "C", "D").inOrder()
            assertThat(titles(playlist)).containsExactly("D", "A", "B", "C").inOrder()
        }

    @Test
    fun changesNothingWhenATrackLeftBeforeTheMoveIsSaved() =
        runTest {
            // Arrange (US-036 QA-08)
            val playlist = playlistOf("A", "B", "C", "D")
            database.trackDao().deleteExcept(listOf("A", "C", "D").map { "content://doc/$it" })

            // Act
            val result = move("D", "DABC", playlist)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.ReorderMismatch))
            assertThat(titles(playlist)).containsExactly("A", "C", "D").inOrder()
        }

    @Test
    fun keepsTheNewOrderWhenTheLibraryIsScannedOrThePlaylistIsRenamed() =
        runTest {
            // Arrange (US-036 QA-12)
            val playlist = playlistOf("A", "B", "C", "D")
            move("D", "DABC", playlist)

            // Act - every file is still there
            database.trackDao().deleteExcept(listOf("A", "B", "C", "D").map { "content://doc/$it" })
            repository.rename(playlist, "Gimnasio", updatedAtMs = 5)

            // Assert
            assertThat(titles(playlist)).containsExactly("D", "A", "B", "C").inOrder()
        }

    @Test
    fun leavesNoGapsWhenATrackIsMovedAfterRemovingAndAdding() =
        runTest {
            // Arrange (US-036 QA-13)
            val playlist = playlistOf("A", "B", "C", "D")
            move("D", "DABC", playlist)

            // Act
            remove("A", playlist)
            add("A", playlist)
            val withALast = titles(playlist)
            val placesWithGap = places(playlist)
            move("A", "ADBC", playlist)

            // Assert
            assertThat(withALast).containsExactly("D", "B", "C", "A").inOrder()
            assertThat(placesWithGap).containsExactly(0, 2, 3, 4).inOrder()
            assertThat(titles(playlist)).containsExactly("A", "D", "B", "C").inOrder()
            assertThat(places(playlist)).containsExactly(0, 1, 2, 3).inOrder()
        }

    @Test
    fun changesOnlyTheOrderAndTheDateOfThatPlaylistWhenATrackIsMoved() =
        runTest {
            // Arrange (US-036 QA-14)
            val playlist = playlistOf("A", "B", "C", "D")
            val other = playlistOf("D", "B")
            val before = ids.values.map { database.trackDao().findById(it) }

            // Act
            move("D", "DABC", playlist)

            // Assert
            assertThat(titles(other)).containsExactly("D", "B").inOrder()
            assertThat(ids.values.map { database.trackDao().findById(it) }).isEqualTo(before)
            assertThat(counts()).containsExactly(4, 2).inOrder()
            assertThat(listOf(playlist, other).map(::date)).containsExactly(4L, 2L).inOrder()
        }

    @Test
    fun keepsThePlaceOfTheTrackNotFoundWhenOthersAreMoved() =
        runTest {
            // Arrange (US-036 QA-15)
            addToLibrary(TrackBuilder().withTitle("X"))
            val moves = listOf("A" to "BCA", "C" to "ACB", "C" to "CAB", "B" to "BAC", "A" to "BAC")
            val playlists = moves.map { playlistOf("A", "X", "B", "C") }
            mark("X", TrackAvailability.MISSING)

            // Act
            val results = moves.zip(playlists).map { (move, playlist) -> move(move.first, move.second, playlist) }
            val seen = playlists.map { titles(it).joinToString("") }
            mark("X", TrackAvailability.AVAILABLE)

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(Unit))
            assertThat(seen).containsExactlyElementsIn(moves.map { it.second }).inOrder()
            assertThat(playlists.map { titles(it).joinToString("") })
                .containsExactly("XBCA", "AXCB", "CAXB", "BAXC", "XBAC")
                .inOrder()
        }

    private companion object {
        const val ROCK = 1L
        const val POP = 2L
        const val ZETA = 2L
    }
}
