package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.PODCAST
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.UNKNOWN
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test of the queue played from a genre and from an artist, compared with its list (US-045). Holds the
 * base data of its `qa.md`: P1 to P7 are the tracks 1 to 7.
 */
@RunWith(AndroidJUnit4::class)
class QueueSourceResolverImplTest {
    private lateinit var database: SonusDatabase
    private lateinit var catalog: CatalogBrowseRepositoryImpl
    private lateinit var queues: QueueSourceResolverImpl
    private var folderId = 0L

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            database = Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java).build()
            catalog = CatalogBrowseRepositoryImpl(database.catalogBrowseDao())
            queues = QueueSourceResolverImpl(database.queueSourceDao())
            listOf(NONE to "", ANDES to "Los Andes", RADIO to "Radio Local", NADIA to "Nadia").forEach { (id, name) ->
                database.artistDao().insertIgnore(Artist(id = id, name = name))
            }
            listOf(NONE to "", ROCK to "Rock", BALLAD to "Balada").forEach { (id, name) ->
                database.genreDao().insertIgnore(Genre(id = id, name = name))
            }
            listOf(
                Album(id = NONE, name = "", artistId = NONE),
                Album(id = CAMINO, name = "Camino", artistId = ANDES),
                Album(id = ARENA, name = "Arena", artistId = NADIA),
                Album(id = RETORNO, name = "Retorno", artistId = ANDES),
            ).forEach { database.albumDao().insertIgnore(it) }
            val folder = SourceFolder(treeUri = "content://tree/a", displayPath = "A", dateAddedMs = 1L)
            folderId = database.sourceFolderDao().insert(folder)
            insert(
                track(1, "Alba", ROCK, ANDES).withAlbumId(CAMINO).withTrackNumber(2),
                track(2, "Bruma", ROCK, NADIA).withAlbumId(ARENA).withTrackNumber(1).withDateAddedMs(2),
                track(3, "Charla", ROCK, RADIO).withContentType(PODCAST),
                track(4, "Duna", ROCK, ANDES).withAlbumId(CAMINO).withTrackNumber(1).withContentType(UNKNOWN),
                track(5, "Eco", BALLAD, ANDES).withAlbumId(RETORNO).withTrackNumber(1),
                track(6, "Faro", ROCK, ANDES)
                    .withAlbumId(CAMINO)
                    .withTrackNumber(3)
                    .withAvailability(TrackAvailability.UNSUPPORTED),
                track(7, "Gira", NONE, NONE),
            )
        }

    @After
    fun tearDown() {
        database.close()
    }

    private fun track(
        id: Long,
        title: String?,
        genreId: Long,
        artistId: Long,
    ) = TrackBuilder()
        .withId(id)
        .withTitle(title)
        .withGenreId(genreId)
        .withArtistId(artistId)
        .withSourceFolderId(folderId)

    private suspend fun insert(vararg tracks: TrackBuilder) = tracks.forEach { database.trackDao().insert(it.build()) }

    private suspend fun genreList(
        id: Long,
        sort: TrackSort = TrackSort.TITLE_ASC,
    ) = catalog.browse(BrowseQuery(genreId = id, sort = sort, isDefinedOnly = true)).first().map { it.id }

    private suspend fun artistList(
        id: Long,
        sort: TrackSort = TrackSort.TITLE_ASC,
    ) = catalog.browse(BrowseQuery(artistId = id, sort = sort, isDefinedOnly = true)).first().map { it.id }

    private suspend fun queued(source: PlaybackSource): List<Long> = queues.resolve(source).map { it.trackId }

    private suspend fun genreQueue(
        id: Long,
        sort: TrackSort = TrackSort.TITLE_ASC,
    ) = queued(PlaybackSource.Genre(id, sort))

    private suspend fun artistQueue(
        id: Long,
        sort: TrackSort = TrackSort.TITLE_ASC,
    ) = queued(PlaybackSource.Artist(id, sort))

    @Test
    fun aGenreQueuesTheTracksItCountsAndLists() =
        runTest {
            // Arrange (QA-01, QA-04)
            val expected = listOf(1L, 2L, 3L, 6L)

            // Act
            val count = catalog.genres(contentType = null).first().single { it.id == ROCK }.trackCount
            val list = genreList(ROCK)
            val queue = genreQueue(ROCK)

            // Assert
            assertThat(count).isEqualTo(expected.size)
            assertThat(list).isEqualTo(expected)
            assertThat(queue).isEqualTo(expected)
        }

    @Test
    fun anArtistQueuesTheTracksItCountsAndLists() =
        runTest {
            // Arrange (QA-02, QA-04)
            insert(track(8, "Hielo", NONE, ANDES))
            val expected = listOf(1L, 5L, 6L, 8L)

            // Act
            val count = catalog.artists(contentType = null).first().single { it.id == ANDES }.trackCount
            val list = artistList(ANDES)
            val queue = artistQueue(ANDES)

            // Assert
            assertThat(count).isEqualTo(expected.size)
            assertThat(list).isEqualTo(expected)
            assertThat(queue).isEqualTo(expected)
        }

    @Test
    fun theQueueOfAGenreFollowsEachSort() =
        runTest {
            // Arrange (QA-08)
            val sorts = TrackSort.entries

            // Act
            val queues = sorts.associateWith { genreQueue(ROCK, it) }

            // Assert
            assertThat(queues)
                .containsExactly(
                    TrackSort.TITLE_ASC,
                    listOf(1L, 2L, 3L, 6L),
                    TrackSort.TITLE_DESC,
                    listOf(6L, 3L, 2L, 1L),
                    TrackSort.ALBUM_ASC,
                    listOf(2L, 1L, 6L, 3L),
                    TrackSort.ARTIST_ASC,
                    listOf(1L, 6L, 2L, 3L),
                    TrackSort.DATE_ADDED_DESC,
                    listOf(2L, 1L, 3L, 6L),
                    TrackSort.TRACK_NUMBER_ASC,
                    listOf(2L, 1L, 6L, 3L),
                )
        }

    @Test
    fun theQueueHasTheOrderOfTheListInEverySort() =
        runTest {
            // Arrange (QA-13): ties of title, and a track without title nor number
            insert(
                track(11, "alba", ROCK, ANDES),
                track(10, "Alba", ROCK, ANDES),
                track(9, title = null, ROCK, ANDES),
            )

            // Act
            val lists = TrackSort.entries.map { genreList(ROCK, it) to artistList(ANDES, it) }
            val queues = TrackSort.entries.map { genreQueue(ROCK, it) to artistQueue(ANDES, it) }

            // Assert
            assertThat(queues).isEqualTo(lists)
            assertThat(lists.first().first).containsExactly(1L, 10L, 11L, 2L, 3L, 6L, 9L).inOrder()
        }

    @Test
    fun theOnesWithoutGenreOrArtistAreQueuedLikeTheOthers() =
        runTest {
            // Arrange (QA-12)
            val lists = listOf(genreList(NONE), artistList(NONE))

            // Act
            val queues = listOf(genreQueue(NONE), artistQueue(NONE))

            // Assert
            assertThat(queues).isEqualTo(lists)
            assertThat(queues.distinct()).containsExactly(listOf(7L))
        }

    @Test
    fun aTrackMovesWithItsGenreAndItsArtist() =
        runTest {
            // Arrange (QA-11)
            val database = database.openHelper.writableDatabase

            // Act
            database.execSQL("UPDATE track SET genreId = $BALLAD WHERE id = 2")
            database.execSQL("UPDATE track SET artistId = $NADIA WHERE id = 1")
            val genres = listOf(genreQueue(ROCK), genreQueue(BALLAD))
            val artists = listOf(artistQueue(ANDES), artistQueue(NADIA))

            // Assert
            assertThat(genres).containsExactly(listOf(1L, 3L, 6L), listOf(2L, 5L)).inOrder()
            assertThat(artists).containsExactly(listOf(5L, 6L), listOf(1L, 2L)).inOrder()
        }

    private companion object {
        const val NONE = 1L
        const val ROCK = 10L
        const val BALLAD = 11L
        const val ANDES = 20L
        const val RADIO = 21L
        const val NADIA = 22L
        const val CAMINO = 30L
        const val ARENA = 31L
        const val RETORNO = 32L
    }
}
