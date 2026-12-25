package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SettingsDao
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SettingsRepositoryImplTest {
    private val dao = mockk<SettingsDao>()

    @Test
    fun `completeOnboarding returns Success when the DAO write succeeds`() =
        runTest {
            // Arrange (Escenario 1)
            coEvery { dao.markOnboardingCompleted() } just Runs
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val result = repository.completeOnboarding()

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            coVerify { dao.markOnboardingCompleted() }
        }

    @Test
    fun `completeOnboarding maps a storage failure to a typed Failure`() =
        runTest {
            // Arrange (Escenario 6): the Room write throws at the border
            coEvery { dao.markOnboardingCompleted() } throws RuntimeException("disk full")
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val result = repository.completeOnboarding()

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
        }

    @Test
    fun `isOnboardingCompleted returns false when the singleton row is missing`() =
        runTest {
            // Arrange (Escenario 5 — defensive default)
            coEvery { dao.isOnboardingCompleted() } returns null
            val repository = SettingsRepositoryImpl(dao)

            // Act + Assert
            assertThat(repository.isOnboardingCompleted()).isFalse()
        }

    @Test
    fun `isOnboardingCompleted reflects the persisted value`() =
        runTest {
            // Arrange (Escenario 3)
            coEvery { dao.isOnboardingCompleted() } returns true
            val repository = SettingsRepositoryImpl(dao)

            // Act + Assert
            assertThat(repository.isOnboardingCompleted()).isTrue()
        }

    @Test
    fun `reads the theme again when the settings change`() =
        runTest {
            // Arrange (US-039)
            every { dao.observeChanges() } returns flowOf(1, 1, 1)
            coEvery { dao.themePreference() } returnsMany
                listOf(ThemePreference.LIGHT, ThemePreference.LIGHT, ThemePreference.DARK)
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val themes = repository.observeTheme().toList()

            // Assert
            assertThat(themes)
                .containsExactly(
                    OperationResult.Success(ThemePreference.LIGHT),
                    OperationResult.Success(ThemePreference.DARK),
                ).inOrder()
        }

    @Test
    fun `follows the system when there is no saved theme`() =
        runTest {
            // Arrange (US-039 RN-01)
            every { dao.observeChanges() } returns flowOf(0)
            coEvery { dao.themePreference() } returns null
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val themes = repository.observeTheme().toList()

            // Assert
            assertThat(themes).containsExactly(OperationResult.Success(ThemePreference.SYSTEM))
        }

    @Test
    fun `emits a typed Failure and keeps observing when the theme cannot be read`() =
        runTest {
            // Arrange (US-039 RN-07): the first read fails, the one after the next change does not
            every { dao.observeChanges() } returns flowOf(1, 1)
            coEvery { dao.themePreference() } throws IllegalArgumentException("unknown name") andThen
                ThemePreference.DARK
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val themes = repository.observeTheme().toList()

            // Assert
            assertThat(themes)
                .containsExactly(
                    OperationResult.Failure(DomainError.SettingsPersistenceFailed),
                    OperationResult.Success(ThemePreference.DARK),
                ).inOrder()
        }

    @Test
    fun `emits a typed Failure when the storage fails while reading the theme`() =
        runTest {
            // Arrange (US-039 RN-07)
            every { dao.observeChanges() } returns flowOf(1)
            coEvery { dao.themePreference() } throws SQLiteException()
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val themes = repository.observeTheme().toList()

            // Assert
            assertThat(themes).containsExactly(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
        }

    @Test
    fun `emits a typed Failure when the changes cannot be observed`() =
        runTest {
            // Arrange (US-039 RN-07)
            val failingChanges: Flow<Int> = flow { throw SQLiteException() }
            every { dao.observeChanges() } returns failingChanges
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val themes = repository.observeTheme().toList()

            // Assert
            assertThat(themes).containsExactly(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
        }

    @Test
    fun `setTheme returns Success when the row changes`() =
        runTest {
            // Arrange (US-039 Scenario 1)
            coEvery { dao.setThemePreference(ThemePreference.DARK) } returns 1
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val result = repository.setTheme(ThemePreference.DARK)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
        }

    @Test
    fun `setTheme returns a typed Failure when the storage fails`() =
        runTest {
            // Arrange (US-039 Scenario 6)
            coEvery { dao.setThemePreference(ThemePreference.DARK) } throws SQLiteException()
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val result = repository.setTheme(ThemePreference.DARK)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
        }

    @Test
    fun `setTheme returns Failure when there is no row to change`() =
        runTest {
            // Arrange (US-039 RN-04)
            coEvery { dao.setThemePreference(ThemePreference.DARK) } returns 0
            val repository = SettingsRepositoryImpl(dao)

            // Act
            val result = repository.setTheme(ThemePreference.DARK)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
        }
}
