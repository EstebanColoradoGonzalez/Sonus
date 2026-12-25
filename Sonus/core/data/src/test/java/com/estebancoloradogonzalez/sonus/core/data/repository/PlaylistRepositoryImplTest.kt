package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.TrackBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaylistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaylistTrackCrossRef
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PlaylistRepositoryImplTest {
    private val database = mockk<SonusDatabase>()
    private val dao = mockk<PlaylistDao>()
    private val trackDao = mockk<TrackDao>()
    private val repository = PlaylistRepositoryImpl(database, dao, trackDao)

    @BeforeEach
    fun setUp() {
        mockkStatic(ROOM_TRANSACTIONS)
        coEvery { database.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            secondArg<suspend () -> Any?>()()
        }
        coEvery { dao.exists(PLAYLIST) } returns true
        coEvery { dao.nextPosition(PLAYLIST) } returns 3
        coEvery { dao.updateDate(any(), any()) } just runs
    }

    @AfterEach
    fun tearDown() = unmockkStatic(ROOM_TRANSACTIONS)

    /** The library has the track like that, or does not have it. */
    private fun trackIs(availability: TrackAvailability?) {
        val track = availability?.let { TrackBuilder().withAvailability(it).build() }
        coEvery { trackDao.findById(TRACK) } returns track
    }

    @Test
    fun `returns the id of the playlist when it is saved`() =
        runTest {
            // Arrange
            val saved = Playlist(name = "Para correr", createdAtMs = 5, updatedAtMs = 5)
            coEvery { dao.insert(saved) } returns 7

            // Act
            val result = repository.create("Para correr", createdAtMs = 5)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(7L))
        }

    @Test
    fun `returns StorageIo when the database fails`() =
        runTest {
            // Arrange (QA-09)
            coEvery { dao.insert(any()) } throws SQLiteException()

            // Act
            val result = repository.create("Para correr", createdAtMs = 5)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }

    @Test
    fun `returns how many playlists have the track when they are counted`() =
        runTest {
            // Arrange (QA-02)
            coEvery { dao.countByTrack(TRACK) } returns 2

            // Act
            val result = repository.countWithTrack(TRACK)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(2))
        }

    @Test
    fun `returns StorageIo when the playlists of a track cannot be counted`() =
        runTest {
            // Arrange
            coEvery { dao.countByTrack(TRACK) } throws SQLiteException()

            // Act
            val result = repository.countWithTrack(TRACK)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }

    @Test
    fun `returns Success when the playlist is renamed`() =
        runTest {
            // Arrange (QA-01)
            coEvery { dao.rename(id = 7, name = "Gimnasio", updatedAtMs = 9) } returns 1

            // Act
            val result = repository.rename(playlistId = 7, newName = "Gimnasio", updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `returns EntityNotFound when there is no playlist to rename`() =
        runTest {
            // Arrange
            coEvery { dao.rename(any(), any(), any()) } returns 0

            // Act
            val result = repository.rename(playlistId = 7, newName = "Gimnasio", updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("playlist", 7)))
        }

    @Test
    fun `returns StorageIo when the database fails to rename`() =
        runTest {
            // Arrange (QA-09)
            coEvery { dao.rename(any(), any(), any()) } throws SQLiteException()

            // Act
            val result = repository.rename(playlistId = 7, newName = "Gimnasio", updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }

    @Test
    fun `adds the track after the last one when it can be played or is marked as not playable`() =
        runTest {
            // Arrange (US-034 QA-01, QA-08)
            coEvery { dao.insertTrack(any()) } returns 1
            val results = mutableListOf<OperationResult<Int>>()

            // Act
            listOf(TrackAvailability.AVAILABLE, TrackAvailability.UNSUPPORTED).forEach {
                trackIs(it)
                results += repository.addTracks(PLAYLIST, listOf(TRACK), updatedAtMs = 9)
            }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Success(1))
            coVerify(exactly = 2) { dao.insertTrack(PlaylistTrackCrossRef(PLAYLIST, TRACK, position = 3)) }
            coVerify(exactly = 2) { dao.updateDate(PLAYLIST, 9) }
        }

    @Test
    fun `adds none and keeps the date when the playlist already has the track`() =
        runTest {
            // Arrange (US-034 QA-02)
            trackIs(TrackAvailability.AVAILABLE)
            coEvery { dao.insertTrack(any()) } returns -1

            // Act
            val result = repository.addTracks(PLAYLIST, listOf(TRACK), updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(0))
            coVerify(exactly = 0) { dao.updateDate(any(), any()) }
        }

    @Test
    fun `returns EntityNotFound and writes nothing when the track is not in the library or was not found`() =
        runTest {
            // Arrange (US-034 QA-08)
            val results = mutableListOf<OperationResult<Any>>()

            // Act
            listOf(null, TrackAvailability.MISSING).forEach {
                trackIs(it)
                results += repository.addTracks(PLAYLIST, listOf(TRACK), updatedAtMs = 9)
                results += repository.create("Viajes", createdAtMs = 9, firstTrackId = TRACK)
            }

            // Assert
            assertThat(results.distinct())
                .containsExactly(OperationResult.Failure(DomainError.EntityNotFound("track", TRACK)))
            coVerify(exactly = 0) { dao.insert(any()) }
            coVerify(exactly = 0) { dao.insertTrack(any()) }
        }

    @Test
    fun `returns EntityNotFound when there is no playlist to add the track to`() =
        runTest {
            // Arrange
            trackIs(TrackAvailability.AVAILABLE)
            coEvery { dao.exists(PLAYLIST) } returns false

            // Act
            val result = repository.addTracks(PLAYLIST, listOf(TRACK), updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("playlist", PLAYLIST)))
        }

    @Test
    fun `returns StorageIo when the track cannot be saved`() =
        runTest {
            // Arrange (US-034 QA-06, QA-07)
            trackIs(TrackAvailability.AVAILABLE)
            coEvery { dao.insert(any()) } returns PLAYLIST
            coEvery { dao.insertTrack(any()) } throws SQLiteException()

            // Act
            val added = repository.addTracks(PLAYLIST, listOf(TRACK), updatedAtMs = 9)
            val created = repository.create("Viajes", createdAtMs = 9, firstTrackId = TRACK)

            // Assert
            assertThat(listOf(added, created).distinct())
                .containsExactly(OperationResult.Failure(DomainError.StorageIo))
        }

    @Test
    fun `removes the track and changes the date when the playlist has it`() =
        runTest {
            // Arrange (US-035 QA-01)
            coEvery { dao.deleteTrack(PLAYLIST, TRACK) } returns 1

            // Act
            val result = repository.removeTrack(PLAYLIST, TRACK, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(true))
            coVerify(exactly = 1) { dao.updateDate(PLAYLIST, 9) }
        }

    @Test
    fun `removes none and keeps the date when the playlist does not have the track`() =
        runTest {
            // Arrange (US-035 QA-11)
            coEvery { dao.deleteTrack(PLAYLIST, TRACK) } returns 0

            // Act
            val result = repository.removeTrack(PLAYLIST, TRACK, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(false))
            coVerify(exactly = 0) { dao.updateDate(any(), any()) }
        }

    @Test
    fun `returns StorageIo when the track cannot be removed`() =
        runTest {
            // Arrange (US-035 QA-08)
            coEvery { dao.deleteTrack(any(), any()) } throws SQLiteException()

            // Act
            val result = repository.removeTrack(PLAYLIST, TRACK, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }

    /** The playlist has the tracks 40, 41 and 42, with a gap between the first two. */
    private fun playlistHasThreeTracks() {
        coEvery { dao.getTracks(PLAYLIST) } returns
            listOf(40L to 0, 41L to 2, 42L to 3).map { (id, place) -> PlaylistTrackCrossRef(PLAYLIST, id, place) }
        coEvery { dao.getMissingTrackIds(PLAYLIST) } returns emptyList()
        coEvery { dao.releasePositions(PLAYLIST) } just runs
        coEvery { dao.updateTracks(any()) } just runs
    }

    @Test
    fun `releases the positions before writing them without gaps when a track is moved`() =
        runTest {
            // Arrange (US-036 QA-01)
            playlistHasThreeTracks()
            val places =
                listOf(42L, 40L, 41L).mapIndexed { place, id -> PlaylistTrackCrossRef(PLAYLIST, id, place) }

            // Act
            val result = repository.reorder(PLAYLIST, listOf(42, 40, 41), movedTrackId = 42, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            coVerifyOrder {
                dao.releasePositions(PLAYLIST)
                dao.updateTracks(places)
                dao.updateDate(PLAYLIST, 9)
            }
        }

    @Test
    fun `writes nothing when the track is left in its place`() =
        runTest {
            // Arrange (US-036 QA-04)
            playlistHasThreeTracks()

            // Act
            val result = repository.reorder(PLAYLIST, listOf(40, 41, 42), movedTrackId = 41, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            coVerify(exactly = 0) { dao.updateTracks(any()) }
            coVerify(exactly = 0) { dao.updateDate(any(), any()) }
        }

    @Test
    fun `returns ReorderMismatch and writes nothing when the playlist is another one`() =
        runTest {
            // Arrange (US-036 QA-08)
            playlistHasThreeTracks()

            // Act
            val result = repository.reorder(PLAYLIST, listOf(42, 40), movedTrackId = 42, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.ReorderMismatch))
            coVerify(exactly = 0) { dao.updateTracks(any()) }
            coVerify(exactly = 0) { dao.updateDate(any(), any()) }
        }

    @Test
    fun `returns StorageIo when the new order cannot be saved`() =
        runTest {
            // Arrange (US-036 QA-07)
            playlistHasThreeTracks()
            coEvery { dao.updateTracks(any()) } throws SQLiteException()

            // Act
            val result = repository.reorder(PLAYLIST, listOf(42, 40, 41), movedTrackId = 42, updatedAtMs = 9)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }

    @Test
    fun `returns Success when the playlist is deleted`() =
        runTest {
            // Arrange (US-037 QA-01)
            coEvery { dao.delete(PLAYLIST) } returns 1

            // Act
            val result = repository.delete(PLAYLIST)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `returns EntityNotFound when there is no playlist to delete`() =
        runTest {
            // Arrange (US-037 QA-11)
            coEvery { dao.delete(PLAYLIST) } returns 0

            // Act
            val result = repository.delete(PLAYLIST)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EntityNotFound("playlist", PLAYLIST)))
        }

    @Test
    fun `returns StorageIo when the database fails to delete`() =
        runTest {
            // Arrange (US-037 QA-08)
            coEvery { dao.delete(PLAYLIST) } throws SQLiteException()

            // Act
            val result = repository.delete(PLAYLIST)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }

    private companion object {
        const val ROOM_TRANSACTIONS = "androidx.room.RoomDatabaseKt"
        const val PLAYLIST = 7L
        const val TRACK = 40L
    }
}
