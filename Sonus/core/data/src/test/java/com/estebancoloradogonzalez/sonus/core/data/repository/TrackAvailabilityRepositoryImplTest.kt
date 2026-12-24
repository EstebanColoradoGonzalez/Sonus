package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.fake.FakeSafDataSource
import com.estebancoloradogonzalez.sonus.core.data.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrackAvailabilityRepositoryImplTest {
    private val trackDao = mockk<TrackDao>(relaxUnitFun = true)

    @BeforeEach
    fun setUp() {
        coEvery { trackDao.findUriById(TRACK) } returns FILE
    }

    private fun TestScope.repository(missing: Set<String> = emptySet()) =
        TrackAvailabilityRepositoryImpl(
            trackDao,
            FakeSafDataSource(missingUris = missing),
            TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
        )

    @Test
    fun `marks the track as unsupported when its file is damaged`() =
        runTest {
            // Arrange
            val repository = repository()

            // Act
            val cause = repository.registerFailure(TRACK, isDamaged = true)

            // Assert
            assertThat(cause).isEqualTo(TrackAvailability.UNSUPPORTED)
            coVerify(exactly = 1) { trackDao.updateAvailability(TRACK, TrackAvailability.UNSUPPORTED) }
        }

    @Test
    fun `marks the track as missing when its file is gone`() =
        runTest {
            // Arrange
            val repository = repository(missing = setOf(FILE))

            // Act
            val cause = repository.registerFailure(TRACK, isDamaged = false)

            // Assert
            assertThat(cause).isEqualTo(TrackAvailability.MISSING)
            coVerify(exactly = 1) { trackDao.updateAvailability(TRACK, TrackAvailability.MISSING) }
        }

    @Test
    fun `leaves the track as it was when nothing proves that its file is gone`() =
        runTest {
            // Arrange
            val repository = repository()

            // Act
            val cause = repository.registerFailure(TRACK, isDamaged = false)

            // Assert
            assertThat(cause).isEqualTo(TrackAvailability.AVAILABLE)
            coVerify(exactly = 0) { trackDao.updateAvailability(any(), any()) }
        }

    @Test
    fun `returns the cause when the mark cannot be saved`() =
        runTest {
            // Arrange
            coEvery { trackDao.updateAvailability(any(), any()) } throws mockk<SQLiteException>(relaxed = true)
            val repository = repository()

            // Act
            val cause = repository.registerFailure(TRACK, isDamaged = true)

            // Assert
            assertThat(cause).isEqualTo(TrackAvailability.UNSUPPORTED)
        }

    @Test
    fun `leaves the track as it was when the catalog cannot be read`() =
        runTest {
            // Arrange
            coEvery { trackDao.findUriById(TRACK) } throws mockk<SQLiteException>(relaxed = true)
            val repository = repository(missing = setOf(FILE))

            // Act
            val cause = repository.registerFailure(TRACK, isDamaged = false)

            // Assert
            assertThat(cause).isEqualTo(TrackAvailability.AVAILABLE)
            coVerify(exactly = 0) { trackDao.updateAvailability(any(), any()) }
        }

    private companion object {
        const val TRACK = 3L
        const val FILE = "content://doc/c"
    }
}
