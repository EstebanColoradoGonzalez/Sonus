package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveThemeUseCaseTest {
    private val unreadable = OperationResult.Failure(DomainError.SettingsPersistenceFailed)

    @Test
    fun `emits the new theme when the saved one changes`() =
        runTest {
            // Arrange
            val repository = FakeSettingsRepository()
            val themes = mutableListOf<ThemePreference>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                ObserveThemeUseCase(repository)().toList(themes)
            }

            // Act
            repository.themeRead.value = OperationResult.Success(ThemePreference.DARK)

            // Assert
            assertThat(themes).containsExactly(ThemePreference.SYSTEM, ThemePreference.DARK).inOrder()
        }

    @Test
    fun `follows the system when the saved theme cannot be read and recovers when it can`() =
        runTest {
            // Arrange (RN-07)
            val repository = FakeSettingsRepository(initialTheme = unreadable)
            val themes = mutableListOf<ThemePreference>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                ObserveThemeUseCase(repository)().toList(themes)
            }

            // Act
            repository.themeRead.value = OperationResult.Success(ThemePreference.DARK)

            // Assert
            assertThat(themes).containsExactly(ThemePreference.SYSTEM, ThemePreference.DARK).inOrder()
        }
}
