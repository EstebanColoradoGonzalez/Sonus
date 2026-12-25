package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SetThemeUseCaseTest {
    private val unreadable = OperationResult.Failure(DomainError.SettingsPersistenceFailed)

    @Test
    fun `saves the theme when it is not the saved one`() =
        runTest {
            // Arrange
            val repository = FakeSettingsRepository()
            val useCase = SetThemeUseCase(repository)

            // Act
            val result = useCase(SettingsCommand.SetTheme(ThemePreference.DARK))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(repository.themeRead.value).isEqualTo(OperationResult.Success(ThemePreference.DARK))
        }

    @Test
    fun `succeeds without writing when the theme is already the saved one`() =
        runTest {
            // Arrange (RN-05): a write would fail, and must not even be tried
            val repository =
                FakeSettingsRepository(
                    initialTheme = OperationResult.Success(ThemePreference.DARK),
                    failOnSetTheme = true,
                )
            val useCase = SetThemeUseCase(repository)

            // Act
            val result = useCase(SettingsCommand.SetTheme(ThemePreference.DARK))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(repository.themeWrites).isEmpty()
        }

    @Test
    fun `saves even the theme shown as chosen when the saved one cannot be read`() =
        runTest {
            // Arrange (RN-07)
            val repository = FakeSettingsRepository(initialTheme = unreadable)
            val useCase = SetThemeUseCase(repository)

            // Act
            val result = useCase(SettingsCommand.SetTheme(ThemePreference.SYSTEM))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(repository.themeWrites).containsExactly(ThemePreference.SYSTEM)
        }

    @Test
    fun `returns the failure and tries only once when the theme cannot be saved`() =
        runTest {
            // Arrange (Scenario 6)
            val repository = FakeSettingsRepository(failOnSetTheme = true)
            val useCase = SetThemeUseCase(repository)

            // Act
            val result = useCase(SettingsCommand.SetTheme(ThemePreference.DARK))

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
            assertThat(repository.themeWrites).containsExactly(ThemePreference.DARK)
        }
}
