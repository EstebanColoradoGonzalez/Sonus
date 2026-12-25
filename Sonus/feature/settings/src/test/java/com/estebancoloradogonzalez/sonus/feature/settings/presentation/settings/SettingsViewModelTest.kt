package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveThemeUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.SetThemeUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val observeTheme = mockk<ObserveThemeUseCase>()
    private val setTheme = mockk<SetThemeUseCase>()
    private val savedTheme = MutableStateFlow(ThemePreference.SYSTEM)
    private val failure = OperationResult.Failure(DomainError.SettingsPersistenceFailed)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observeTheme() } returns savedTheme
        ThemePreference.entries.forEach { savingWorksFor(it) }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun savingWorksFor(theme: ThemePreference) {
        coEvery { setTheme(SettingsCommand.SetTheme(theme)) } coAnswers {
            savedTheme.value = theme
            OperationResult.Success(Unit)
        }
    }

    private fun savingFailsFor(theme: ThemePreference) {
        coEvery { setTheme(SettingsCommand.SetTheme(theme)) } returns failure
    }

    private fun viewModel() = SettingsViewModel(observeTheme, setTheme)

    @Test
    fun `shows no option as chosen when the theme is not known yet`() {
        // Arrange
        every { observeTheme() } returns emptyFlow()

        // Act
        val vm = viewModel()

        // Assert
        assertThat(vm.uiState.value.theme).isNull()
    }

    @Test
    fun `shows the touched option as chosen without notices when it is saved`() =
        runTest {
            // Arrange (Scenario 1)
            val vm = viewModel()

            // Act
            vm.onThemeSelected(ThemePreference.DARK)

            // Assert
            assertThat(vm.uiState.value.theme).isEqualTo(ThemePreference.DARK)
            vm.events.test { expectNoEvents() }
        }

    @Test
    fun `keeps the previous option and tells it when the theme cannot be saved`() =
        runTest {
            // Arrange (Scenario 6)
            savedTheme.value = ThemePreference.LIGHT
            savingFailsFor(ThemePreference.DARK)
            val vm = viewModel()

            // Act
            vm.onThemeSelected(ThemePreference.DARK)

            // Assert
            assertThat(vm.uiState.value.theme).isEqualTo(ThemePreference.LIGHT)
            vm.events.test {
                assertThat(awaitItem()).isEqualTo(SettingsEvent.NotifyThemeNotSaved)
                expectNoEvents()
            }
        }

    @Test
    fun `changes the theme when it is touched again after a failure`() =
        runTest {
            // Arrange (Scenario 6)
            savingFailsFor(ThemePreference.DARK)
            val vm = viewModel()
            vm.onThemeSelected(ThemePreference.DARK)
            savingWorksFor(ThemePreference.DARK)

            // Act
            vm.onThemeSelected(ThemePreference.DARK)

            // Assert
            assertThat(vm.uiState.value.theme).isEqualTo(ThemePreference.DARK)
        }

    @Test
    fun `keeps the last touch when several arrive while the first one is being saved`() =
        runTest {
            // Arrange (RN-05)
            val firstSave = CompletableDeferred<Unit>()
            coEvery { setTheme(SettingsCommand.SetTheme(ThemePreference.DARK)) } coAnswers {
                firstSave.await()
                savedTheme.value = ThemePreference.DARK
                OperationResult.Success(Unit)
            }
            val vm = viewModel()
            vm.onThemeSelected(ThemePreference.DARK)
            vm.onThemeSelected(ThemePreference.LIGHT)
            val whileSaving = vm.uiState.value.theme

            // Act
            firstSave.complete(Unit)

            // Assert
            assertThat(whileSaving).isEqualTo(ThemePreference.SYSTEM)
            assertThat(vm.uiState.value.theme).isEqualTo(ThemePreference.LIGHT)
        }

    @Test
    fun `keeps the last saved option and tells it when only the second touch fails`() =
        runTest {
            // Arrange (RN-05)
            savingFailsFor(ThemePreference.LIGHT)
            val vm = viewModel()

            // Act
            vm.onThemeSelected(ThemePreference.DARK)
            vm.onThemeSelected(ThemePreference.LIGHT)

            // Assert
            assertThat(vm.uiState.value.theme).isEqualTo(ThemePreference.DARK)
            vm.events.test {
                assertThat(awaitItem()).isEqualTo(SettingsEvent.NotifyThemeNotSaved)
                expectNoEvents()
            }
        }

    @Test
    fun `saves every touch when the screen is closed before they end`() =
        runTest {
            // Arrange (RN-05)
            val firstSave = CompletableDeferred<Unit>()
            coEvery { setTheme(SettingsCommand.SetTheme(ThemePreference.DARK)) } coAnswers {
                firstSave.await()
                savedTheme.value = ThemePreference.DARK
                OperationResult.Success(Unit)
            }
            val vm = viewModel()
            val store = ViewModelStore().apply { put("settings", vm) }
            vm.onThemeSelected(ThemePreference.DARK)
            vm.onThemeSelected(ThemePreference.LIGHT)

            // Act
            store.clear()
            firstSave.complete(Unit)

            // Assert
            assertThat(savedTheme.value).isEqualTo(ThemePreference.LIGHT)
        }
}
