package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.SessionPointerKeeper
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.deleteExcept
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.PLAYBACK_STATE_SINGLETON_SEED
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test of what [SessionRepositoryImpl] saves and reads to restore the session, and of the place that
 * [SessionPointerKeeper] keeps when the current track is purged (US-030). The queue holds the tracks 1 to 4, the third
 * one a `PODCAST` with a listening point, and the session is at the second one.
 */
@RunWith(AndroidJUnit4::class)
class SavedSessionTest {
    private lateinit var database: SonusDatabase
    private lateinit var repository: SessionRepositoryImpl
    private lateinit var keeper: SessionPointerKeeper

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            database =
                Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java)
                    .addCallback(
                        object : RoomDatabase.Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                PLAYBACK_STATE_SINGLETON_SEED.forEach(db::execSQL)
                            }
                        },
                    ).build()
            repository =
                SessionRepositoryImpl(
                    database,
                    database.queueDao(),
                    database.playbackStateDao(),
                    database.playbackProgressDao(),
                    database.activePlaybackDao(),
                )
            keeper =
                SessionPointerKeeper(
                    database.queueDao(),
                    database.playbackStateDao(),
                    database.playbackProgressDao(),
                )
            database.artistDao().insertIgnore(Artist(id = 1, name = ""))
            database.genreDao().insertIgnore(Genre(id = 1, name = ""))
            database.albumDao().insertIgnore(Album(id = 1, name = "", artistId = 1))
            val folder = SourceFolder(treeUri = "content://tree/a", displayPath = "A", dateAddedMs = 1L)
            val folderId = database.sourceFolderDao().insert(folder)
            (1L..4L).forEach { database.trackDao().insert(track(it, folderId)) }
            database.playbackProgressDao().upsert(PlaybackProgress(trackId = 3, positionMs = POINT_MS))
        }

    @After
    fun tearDown() {
        database.close()
    }

    private fun track(
        id: Long,
        folderId: Long,
    ) = Track(
        id = id,
        uri = uriOf(id),
        title = "Title",
        artistId = 1,
        albumId = 1,
        genreId = 1,
        sourceFolderId = folderId,
        contentType = if (id == 3L) ContentType.PODCAST else ContentType.MUSIC,
        trackNumber = null,
        releaseYear = null,
        durationMs = 245_000L,
        hasEmbeddedArtwork = false,
        availability = TrackAvailability.AVAILABLE,
        fileLastModifiedMs = 1L,
        dateAddedMs = 1L,
    )

    /** The queue plays in the order of [playbackPositions], by track, and starts at the second track. */
    private suspend fun play(playbackPositions: List<Int> = listOf(0, 1, 2, 3)) =
        repository.replaceActiveQueue(
            entries = playbackPositions.mapIndexed { index, place -> QueueEntry(index + 1L, index, place) },
            startPlaybackPosition = playbackPositions[1],
            startPositionMs = 0,
        )

    private suspend fun purge(vararg trackIds: Long) =
        keeper.keepingPlace {
            val kept = (1L..4L).filter { it !in trackIds }
            database.trackDao().deleteExcept(kept.map(::uriOf))
        }

    private suspend fun currentTrackId(): Long? {
        val session = repository.savedSession()
        return session?.tracks?.firstOrNull { it.queueItemId == session.currentQueueItemId }?.trackId
    }

    @Test
    fun theQueue_staysTheSameWhenItsTracksAreEdited() =
        runTest {
            // Arrange (US-045 QA-14)
            database.genreDao().insertIgnore(Genre(id = 2, name = "Balada"))
            play()
            val before = repository.savedSession()!!

            // Act
            database.openHelper.writableDatabase.execSQL("UPDATE track SET genreId = 2, title = 'Z' WHERE id = 2")
            val after = repository.savedSession()!!

            // Assert
            assertThat(after.tracks.map { it.trackId }).containsExactly(1L, 2L, 3L, 4L).inOrder()
            assertThat(after.currentQueueItemId).isEqualTo(before.currentQueueItemId)
        }

    @Test
    fun aQueueLongerThanAStatement_keepsBothOrders() =
        runTest {
            // Arrange (US-041 RN-12)
            val trackIds = List(LONG_QUEUE) { it % 4 + 1L }
            val entries = trackIds.mapIndexed { index, trackId -> QueueEntry(trackId, index, index) }

            // Act
            repository.replaceActiveQueue(entries, startPlaybackPosition = LONG_QUEUE - 2, startPositionMs = 0)
            val saved = repository.savedSession()!!
            val ids = saved.tracks.map { it.queueItemId }
            repository.persistShuffle(isEnabled = true, ids.reversed())

            // Assert
            assertThat(saved.tracks.map { it.trackId }).isEqualTo(trackIds)
            assertThat(saved.currentQueueItemId).isEqualTo(ids[LONG_QUEUE - 2])
            assertThat(database.queueDao().getAllByPlaybackOrder().map { it.id }).isEqualTo(ids.reversed())
            assertThat(repository.savedSession()!!.tracks.map { it.queueItemId }).isEqualTo(ids)
        }

    @Test
    fun aNewQueueIsSavedWithoutRepetition_andShuffleStaysAsItWas() =
        runTest {
            // Arrange (US-041 RN-10, RN-11)
            play()
            repository.persistRepeatMode(RepeatMode.ALL)
            val ids = repository.savedSession()!!.tracks.map { it.queueItemId }
            repository.persistShuffle(isEnabled = true, ids)

            // Act
            val before = repository.savedSession()!!
            play()
            val after = repository.savedSession()!!

            // Assert
            assertThat(before.repeatMode).isEqualTo(RepeatMode.ALL)
            assertThat(after.repeatMode).isEqualTo(RepeatMode.OFF)
            assertThat(after.shuffleEnabled).isTrue()
        }

    @Test
    fun readsWhatWasSaved() =
        runTest {
            // Arrange
            play(listOf(3, 0, 1, 2))
            repository.persistPause(positionMs = 80_000, podcastTrackId = null)

            // Act
            val session = repository.savedSession()!!

            // Assert
            assertThat(session.tracks.map { it.trackId }).containsExactly(1L, 2L, 3L, 4L).inOrder()
            assertThat(session.order.positions).containsExactly(1, 2, 3, 0).inOrder()
            assertThat(session.tracks.map { it.listeningPointMs }).containsExactly(0L, 0L, POINT_MS, 0L).inOrder()
            assertThat(session.positionMs).isEqualTo(80_000L)
            assertThat(session.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
        }

    @Test
    fun readsNothingWhenTheQueueIsEmpty() =
        runTest {
            // Arrange
            play()
            purge(1, 2, 3, 4)

            // Act
            val session = repository.savedSession()

            // Assert
            assertThat(session).isNull()
            assertThat(database.playbackStateDao().get()?.currentQueueItemId).isNull()
        }

    @Test
    fun leavesTheSessionAsPausedOnceItIsAskedToSound() =
        runTest {
            // Arrange
            play()
            val afterPlaying = repository.savedSession()!!
            repository.persistStopped(afterPlaying.currentQueueItemId!!, positionMs = 60_000)
            val afterStopping = repository.savedSession()!!

            // Act
            repository.persistOpened()

            // Assert
            assertThat(afterPlaying.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            assertThat(afterStopping.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
            assertThat(repository.savedSession()).isEqualTo(afterStopping.copy(resumeStatus = ResumeStatus.PAUSED))
        }

    @Test
    fun pointsAtTheListeningPointOfTheNextTrackWhenTheCurrentOneIsPurged() =
        runTest {
            // Arrange
            play()
            repository.persistPause(positionMs = 80_000, podcastTrackId = null)

            // Act
            purge(2)

            // Assert
            assertThat(currentTrackId()).isEqualTo(3L)
            assertThat(repository.savedSession()?.positionMs).isEqualTo(POINT_MS)
        }

    @Test
    fun followsTheOrderItPlaysInWhenTheCurrentTrackIsPurged() =
        runTest {
            // Arrange
            play(listOf(3, 0, 2, 1))

            // Act
            purge(2)

            // Assert
            assertThat(currentTrackId()).isEqualTo(4L)
            assertThat(repository.savedSession()?.positionMs).isEqualTo(0L)
        }

    @Test
    fun pointsAtTheFirstTrackWhenTheLastOneIsPurged() =
        runTest {
            // Arrange
            play(listOf(0, 3, 1, 2))

            // Act
            purge(2)

            // Assert
            assertThat(currentTrackId()).isEqualTo(1L)
        }

    @Test
    fun keepsTheSessionUntouchedWhenOtherTracksArePurged() =
        runTest {
            // Arrange
            play()
            repository.persistPause(positionMs = 80_000, podcastTrackId = null)
            val before = database.playbackStateDao().get()

            // Act
            purge(1, 3)

            // Assert
            assertThat(database.playbackStateDao().get()).isEqualTo(before)
        }

    private companion object {
        const val POINT_MS = 120_000L

        /** It takes three statements to save it. */
        const val LONG_QUEUE = 700

        fun uriOf(trackId: Long): String = "content://doc/$trackId"
    }
}
