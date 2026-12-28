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
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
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
 * Instrumented test of where the tracks without a type are seen, and of the queue played from each list (US-041). Holds
 * the base data of its `qa.md`: P1 to P6 are the tracks 1 to 6.
 */
@RunWith(AndroidJUnit4::class)
class UndefinedTracksTest {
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
            listOf(1L to "", ANDES to "Los Andes", RADIO to "Radio Local", NADIA to "Nadia").forEach { (id, name) ->
                database.artistDao().insertIgnore(Artist(id = id, name = name))
            }
            listOf(1L to "", ROCK to "Rock", INTERVIEW to "Entrevista", AMBIENT to "Ambiental").forEach { (id, name) ->
                database.genreDao().insertIgnore(Genre(id = id, name = name))
            }
            database.albumDao().insertIgnore(Album(id = 1, name = "", artistId = 1))
            database.albumDao().insertIgnore(Album(id = CAMINO, name = "Camino", artistId = ANDES))
            database.albumDao().insertIgnore(Album(id = ARENA, name = "Arena", artistId = NADIA))
            val folder = SourceFolder(treeUri = "content://tree/a", displayPath = "A", dateAddedMs = 1L)
            folderId = database.sourceFolderDao().insert(folder)
            listOf(
                inCamino(1, "Alba", MUSIC, number = 2),
                inCamino(2, "Bruma", UNKNOWN, number = 1).withEmbeddedArtwork(),
                track(3, "Charla", PODCAST).withArtistId(RADIO).withGenreId(INTERVIEW),
                track(4, "Duna", UNKNOWN).withArtistId(NADIA).withAlbumId(ARENA).withGenreId(AMBIENT),
                inCamino(5, "Eco", MUSIC, number = 3),
                inCamino(6, "Faro", MUSIC, number = 4).withAvailability(TrackAvailability.UNSUPPORTED),
            ).forEach { database.trackDao().insert(it.build()) }
        }

    @After
    fun tearDown() {
        database.close()
    }

    /** Without artist, album, genre nor number. */
    private fun track(
        id: Long,
        title: String?,
        type: ContentType,
    ) = TrackBuilder()
        .withId(id)
        .withTitle(title)
        .withContentType(type)
        .withSourceFolderId(folderId)
        .withDateAddedMs(id % 3)

    private fun inCamino(
        id: Long,
        title: String,
        type: ContentType,
        number: Int,
    ) = track(id, title, type).withArtistId(ANDES).withAlbumId(CAMINO).withGenreId(ROCK).withTrackNumber(number)

    private suspend fun define(
        id: Long,
        type: ContentType,
    ) = database.openHelper.writableDatabase.execSQL("UPDATE track SET contentType = '${type.name}' WHERE id = $id")

    private suspend fun listed(query: BrowseQuery): List<Long> = catalog.browse(query).first().map { it.id }

    private suspend fun queued(source: PlaybackSource): List<Long> = queues.resolve(source).map { it.trackId }

    /** Every genre, artist and album, with how many tracks each one says it has. */
    private suspend fun dimensions(): List<Map<String, Int>> =
        listOf(
            catalog.genres(contentType = null).first().associate { it.name to it.trackCount },
            catalog.artists(genreId = null, contentType = null).first().associate { it.name to it.trackCount },
            catalog.albums(artistId = null, contentType = null).first().associate { it.name to it.trackCount },
        )

    @Test
    fun eachTabListsItsTracks() =
        runTest {
            // Arrange (QA-01, QA-02)
            val types = listOf(null, UNKNOWN, MUSIC, PODCAST)

            // Act
            val lists = types.map { listed(BrowseQuery(contentType = it)) }

            // Assert
            assertThat(lists)
                .containsExactly(listOf(1L, 2L, 3L, 4L, 5L, 6L), listOf(2L, 4L), listOf(1L, 5L, 6L), listOf(3L))
                .inOrder()
        }

    @Test
    fun genresArtistsAndAlbumsNeitherListNorCountTheUndefinedOnes() =
        runTest {
            // Arrange (QA-03): the only artwork of the album is the one of an undefined track

            // Act
            val dimensions = dimensions()
            val rockArtists = catalog.artists(ROCK, contentType = null).first().map { it.trackCount }
            val camino = catalog.albums(ANDES, contentType = null).first().single()
            val tracks = listed(BrowseQuery(albumId = CAMINO))

            // Assert
            assertThat(dimensions).isEqualTo(DEFINED_DIMENSIONS)
            assertThat(rockArtists).containsExactly(3)
            assertThat(camino.artworkUri).isNull()
            assertThat(tracks).containsExactly(1L, 5L, 6L).inOrder()
        }

    @Test
    fun searchingFindsAnUndefinedTrackOnlyWhereItIsSeen() =
        runTest {
            // Arrange (QA-04)
            val everywhere = BrowseQuery(textFilter = "Bruma")
            val defined = everywhere.copy(isDefinedOnly = true)
            val hidden =
                listOf(
                    defined,
                    defined.copy(genreId = ROCK),
                    defined.copy(artistId = ANDES),
                    everywhere.copy(albumId = CAMINO),
                )

            // Act
            val seen = listed(everywhere)
            val found = hidden.flatMap { listed(it) }

            // Assert
            assertThat(seen).containsExactly(2L)
            assertThat(found).isEmpty()
        }

    @Test
    fun aTrackEntersAndLeavesTheDimensionsWithItsType() =
        runTest {
            // Arrange (QA-05, QA-18)
            define(4, MUSIC)

            // Act
            val defined = dimensions()
            val undefinedMeanwhile = listed(BrowseQuery(contentType = UNKNOWN))
            define(4, UNKNOWN)
            val back = dimensions()
            val arena = listed(BrowseQuery(albumId = ARENA))

            // Assert
            assertThat(defined.map { it.keys }).isEqualTo(
                listOf(
                    setOf("Ambiental", "Entrevista", "Rock"),
                    setOf("Los Andes", "Nadia", "Radio Local"),
                    setOf("Arena", "Camino", ""),
                ),
            )
            assertThat(undefinedMeanwhile).containsExactly(2L)
            assertThat(back).isEqualTo(DEFINED_DIMENSIONS)
            assertThat(arena).isEmpty()
        }

    @Test
    fun theQueueHasTheOrderOfTheListInEverySort() =
        runTest {
            // Arrange (QA-07): ties of title, and a track without any data
            val ties = listOf(inCamino(9, "duna", MUSIC, number = 1), inCamino(8, "Duna", MUSIC, number = 1))
            (ties + track(7, title = null, MUSIC)).forEach { database.trackDao().insert(it.build()) }
            val cases = TrackSort.entries.flatMap { sort -> listOf(null, MUSIC, UNKNOWN).map { it to sort } }

            // Act
            val lists = cases.map { (type, sort) -> listed(BrowseQuery(contentType = type, sort = sort)) }
            val queues = cases.map { (type, sort) -> queued(PlaybackSource.Library(type, sort)) }

            // Assert
            assertThat(queues).isEqualTo(lists)
            assertThat(lists.first()).containsExactly(1L, 2L, 3L, 4L, 8L, 9L, 5L, 6L, 7L).inOrder()
        }

    @Test
    fun theQueueOfAnAlbumLeavesOutTheUndefinedOnes() =
        runTest {
            // Arrange (QA-19)
            val source = PlaybackSource.Album(CAMINO)

            // Act
            val queue = queued(source)

            // Assert
            assertThat(queue).containsExactly(1L, 5L, 6L).inOrder()
        }

    private companion object {
        const val ANDES = 20L
        const val RADIO = 21L
        const val NADIA = 22L
        const val ROCK = 10L
        const val INTERVIEW = 11L
        const val AMBIENT = 12L
        const val CAMINO = 30L
        const val ARENA = 31L

        val DEFINED_DIMENSIONS =
            listOf(
                mapOf("Entrevista" to 1, "Rock" to 3),
                mapOf("Los Andes" to 3, "Radio Local" to 1),
                mapOf("Camino" to 3, "" to 1),
            )
    }
}
