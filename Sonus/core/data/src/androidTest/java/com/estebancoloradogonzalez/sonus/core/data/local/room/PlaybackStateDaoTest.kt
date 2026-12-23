package com.estebancoloradogonzalez.sonus.core.data.local.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.PLAYBACK_STATE_SINGLETON_SEED
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented DAO test against an in-memory Room database (coding-standards §5). The singleton is
 * seeded with the shared [PLAYBACK_STATE_SINGLETON_SEED] (mirroring fresh installs). Covers the boot
 * defaults (§6.1) and moving the pointer while leaving repeat/shuffle/resume untouched (`[F-2]`).
 */
@RunWith(AndroidJUnit4::class)
class PlaybackStateDaoTest {
    private lateinit var database: SonusDatabase
    private lateinit var dao: PlaybackStateDao

    @Before
    fun setUp() {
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
        dao = database.playbackStateDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedsTheNominalBootState() =
        runTest {
            val state = dao.get()

            assertThat(state).isNotNull()
            assertThat(state!!.currentQueueItemId).isNull()
            assertThat(state.positionMs).isEqualTo(0L)
            assertThat(state.repeatMode).isEqualTo(RepeatMode.OFF)
            assertThat(state.shuffleEnabled).isFalse()
            assertThat(state.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
        }

    @Test
    fun updatePointerMovesPositionKeepingModeAndResume() =
        runTest {
            dao.updatePointer(queueItemId = 7, positionMs = 42_000)

            val state = dao.get()!!
            assertThat(state.currentQueueItemId).isEqualTo(7L)
            assertThat(state.positionMs).isEqualTo(42_000L)
            assertThat(state.repeatMode).isEqualTo(RepeatMode.OFF)
            assertThat(state.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
        }

    @Test
    fun markPausedPersistsResumeStateAndPositionKeepingPointerAndMode() =
        runTest {
            dao.updatePointer(queueItemId = 7, positionMs = 10_000)

            dao.markPaused(resumeStatus = ResumeStatus.PAUSED, positionMs = 88_000)

            val state = dao.get()!!
            assertThat(state.resumeStatus).isEqualTo(ResumeStatus.PAUSED)
            assertThat(state.positionMs).isEqualTo(88_000L)
            assertThat(state.currentQueueItemId).isEqualTo(7L)
            assertThat(state.repeatMode).isEqualTo(RepeatMode.OFF)
            assertThat(state.shuffleEnabled).isFalse()
        }

    @Test
    fun markStoppedPointsAtTheGivenItemAndPositionKeepingMode() =
        runTest {
            // Arrange
            dao.updatePointer(queueItemId = 7, positionMs = 10_000)
            dao.markPaused(resumeStatus = ResumeStatus.PAUSED, positionMs = 88_000)

            // Act
            dao.markStopped(queueItemId = 9, positionMs = 120_000, resumeStatus = ResumeStatus.STOPPED)

            // Assert
            val state = dao.get()!!
            assertThat(state.currentQueueItemId).isEqualTo(9L)
            assertThat(state.positionMs).isEqualTo(120_000L)
            assertThat(state.resumeStatus).isEqualTo(ResumeStatus.STOPPED)
            assertThat(state.repeatMode).isEqualTo(RepeatMode.OFF)
        }

    @Test
    fun updateRepeatModeSurvivesPointerPauseAndStopWrites() =
        runTest {
            // Arrange
            dao.updateRepeatMode(RepeatMode.ALL)

            // Act
            dao.updatePointer(queueItemId = 7, positionMs = 10_000)
            dao.markPaused(resumeStatus = ResumeStatus.PAUSED, positionMs = 88_000)
            dao.markStopped(queueItemId = 9, positionMs = 120_000, resumeStatus = ResumeStatus.STOPPED)

            // Assert
            assertThat(dao.get()!!.repeatMode).isEqualTo(RepeatMode.ALL)
        }

    @Test
    fun updateRepeatModeKeepsTheSessionUntouched() =
        runTest {
            // Arrange
            dao.markStopped(queueItemId = 9, positionMs = 120_000, resumeStatus = ResumeStatus.STOPPED)
            val before = dao.get()!!

            // Act
            dao.updateRepeatMode(RepeatMode.ONE)

            // Assert
            assertThat(dao.get()).isEqualTo(before.copy(repeatMode = RepeatMode.ONE))
        }

    @Test
    fun updateShuffleEnabledKeepsTheSessionUntouched() =
        runTest {
            // Arrange
            dao.markStopped(queueItemId = 9, positionMs = 120_000, resumeStatus = ResumeStatus.STOPPED)
            val before = dao.get()!!

            // Act
            dao.updateShuffleEnabled(isEnabled = true)

            // Assert
            assertThat(dao.get()).isEqualTo(before.copy(shuffleEnabled = true))
        }
}
