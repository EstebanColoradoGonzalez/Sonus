package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** What happens when the database fails (US-030 RN-11); what is written is covered by the instrumented tests. */
class SessionRepositoryImplTest {
    private val database = mockk<SonusDatabase>()
    private val queueDao = mockk<QueueDao>()
    private val playbackStateDao = mockk<PlaybackStateDao>()
    private val progressDao = mockk<PlaybackProgressDao>()
    private val activePlaybackDao = mockk<ActivePlaybackDao>()
    private val repository =
        SessionRepositoryImpl(database, queueDao, playbackStateDao, progressDao, activePlaybackDao)

    @BeforeEach
    fun setUp() {
        mockkStatic(ROOM_TRANSACTIONS)
        coEvery { database.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            secondArg<suspend () -> Any?>()()
        }
    }

    @AfterEach
    fun tearDown() = unmockkStatic(ROOM_TRANSACTIONS)

    @Test
    fun `goes on and saves the next time when a write fails`() =
        runTest {
            // Arrange
            coEvery { playbackStateDao.updatePointer(any(), any()) } throws SQLiteException() andThen Unit
            coEvery { playbackStateDao.updateResumeStatus(any()) } just runs

            // Act
            repository.persistCurrentTrack(ITEM, positionMs = 10_000)
            repository.persistCurrentTrack(ITEM, positionMs = 20_000)

            // Assert
            coVerify(exactly = 1) { playbackStateDao.updatePointer(ITEM, 20_000) }
            coVerify(exactly = 1) { playbackStateDao.updateResumeStatus(ResumeStatus.PAUSED) }
        }

    @Test
    fun `returns no session and writes nothing when it cannot be read`() =
        runTest {
            // Arrange
            coEvery { playbackStateDao.get() } throws SQLiteException()

            // Act
            val session = repository.savedSession()

            // Assert
            assertThat(session).isNull()
            coVerify(exactly = 0) { playbackStateDao.updatePointer(any(), any()) }
        }

    private companion object {
        const val ROOM_TRANSACTIONS = "androidx.room.RoomDatabaseKt"
        const val ITEM = 7L
    }
}
