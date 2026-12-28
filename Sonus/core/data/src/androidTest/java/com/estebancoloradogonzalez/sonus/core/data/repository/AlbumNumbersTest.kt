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
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented test of the numbers that an album uses. Holds the base data of the `qa.md` of US-042: P1 is track 1. */
@RunWith(AndroidJUnit4::class)
class AlbumNumbersTest {
    private lateinit var database: SonusDatabase
    private lateinit var catalog: CatalogBrowseRepositoryImpl
    private var folderId = 0L

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            database = Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java).build()
            catalog = CatalogBrowseRepositoryImpl(database.catalogBrowseDao())
            database.genreDao().insertIgnore(Genre(id = 1, name = ""))
            listOf(1L to "", FLOYD to "Pink Floyd", WATERS to "Roger Waters").forEach { (id, name) ->
                database.artistDao().insertIgnore(Artist(id = id, name = name))
            }
            listOf(
                Album(id = 1, name = "", artistId = 1),
                Album(id = WALL, name = "The Wall", artistId = FLOYD),
                Album(id = WALL_LIVE, name = "The Wall", artistId = WATERS),
                Album(id = WALL_NO_ARTIST, name = "The Wall", artistId = 1),
                Album(id = WALL_WITH_SPACE, name = "The Wall ", artistId = FLOYD),
                Album(id = ANIMALS, name = "Animals", artistId = FLOYD),
            ).forEach { database.albumDao().insertIgnore(it) }
            val folder = SourceFolder(treeUri = "content://tree/a", displayPath = "A", dateAddedMs = 1L)
            folderId = database.sourceFolderDao().insert(folder)
            listOf(
                track(4, "Mother", null, WALL, FLOYD),
                track(3, "Vera", 4, WALL, FLOYD).withContentType(ContentType.UNKNOWN),
                track(2, "Hey You", 2, WALL, FLOYD),
                track(1, "In the Flesh?", 1, WALL, FLOYD),
                track(6, "The Wall en vivo", 3, WALL_LIVE, WATERS),
                track(7, "Dogs", 1, ANIMALS, FLOYD),
                track(8, "Demo", 5, WALL_NO_ARTIST, 1),
                track(9, "Espacio", 9, WALL_WITH_SPACE, FLOYD),
            ).forEach { insert(it) }
        }

    @After
    fun tearDown() {
        database.close()
    }

    private fun track(
        id: Long,
        title: String?,
        number: Int?,
        albumId: Long,
        artistId: Long,
    ) = TrackBuilder()
        .withId(id)
        .withTitle(title)
        .withTrackNumber(number)
        .withAlbumId(albumId)
        .withArtistId(artistId)
        .withSourceFolderId(folderId)
        .withContentType(ContentType.MUSIC)

    private suspend fun insert(track: TrackBuilder) = database.trackDao().insert(track.build())

    private suspend fun numbersOf(
        album: String,
        artist: String,
    ): List<AlbumTrackNumber> = (catalog.albumNumbers(AlbumKey(album, artist)).first() as OperationResult.Success).data

    @Test
    fun albumNumbersFollowTheNumberAndIncludeUndefinedTracks() =
        runTest {
            // Arrange
            val expected = listOf(1 to "In the Flesh?", 2 to "Hey You", 4 to "Vera", null to "Mother")

            // Act
            val result = numbersOf("The Wall", "Pink Floyd")

            // Assert
            assertThat(result.map { it.number to it.title }).containsExactlyElementsIn(expected).inOrder()
        }

    @Test
    fun albumNumbersPutTracksWithoutTitleFirstAndIgnoreCaseWhenTheNumberIsTheSame() =
        runTest {
            // Arrange
            insert(track(10, "beta", 1, ANIMALS, FLOYD))
            insert(track(11, null, 1, ANIMALS, FLOYD))
            insert(track(12, "Alfa", 1, ANIMALS, FLOYD))

            // Act
            val result = numbersOf("Animals", "Pink Floyd")

            // Assert
            assertThat(result.map { it.title }).containsExactly(null, "Alfa", "beta", "Dogs").inOrder()
        }

    @Test
    fun albumNumbersAreOfTheAlbumWithThatExactNameAndArtist() =
        runTest {
            // Arrange
            val albums = listOf("The Wall" to "Roger Waters", "The Wall" to "", "the wall" to "Pink Floyd")

            // Act
            val result = albums.map { (album, artist) -> numbersOf(album, artist).map { it.trackId } }

            // Assert
            assertThat(result).containsExactly(listOf(6L), listOf(8L), emptyList<Long>()).inOrder()
        }

    @Test
    fun albumNumbersIncludeUnsupportedTracksAndExcludeMissingOnes() =
        runTest {
            // Arrange
            insert(track(10, "Rota", 2, ANIMALS, FLOYD).withAvailability(TrackAvailability.UNSUPPORTED))
            insert(track(11, "Ausente", 3, ANIMALS, FLOYD).withAvailability(TrackAvailability.MISSING))

            // Act
            val result = numbersOf("Animals", "Pink Floyd")

            // Assert
            assertThat(result.map { it.trackId }).containsExactly(7L, 10L).inOrder()
        }

    @Test
    fun albumNumbersAreEmittedAgainWhenATrackChanges() =
        runTest {
            // Arrange
            val numbers = catalog.albumNumbers(AlbumKey("Animals", "Pink Floyd"))
            numbers.first()

            // Act
            insert(track(10, "Sheep", 4, ANIMALS, FLOYD))
            val result = numbers.filter { (it as OperationResult.Success).data.size == 2 }.first()

            // Assert
            assertThat((result as OperationResult.Success).data.map { it.number }).containsExactly(1, 4).inOrder()
        }

    private companion object {
        const val FLOYD = 20L
        const val WATERS = 21L
        const val WALL = 30L
        const val WALL_LIVE = 31L
        const val WALL_NO_ARTIST = 32L
        const val WALL_WITH_SPACE = 33L
        const val ANIMALS = 34L
    }
}
