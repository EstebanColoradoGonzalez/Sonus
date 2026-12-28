package com.estebancoloradogonzalez.sonus.navigation

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CompleteOnboardingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DiscardArtworkDraftUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.IsOnboardingCompletedUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveThemeUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RestoreSessionUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.UpdateLibraryWhileVisibleUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.WritePendingTypesWhileVisibleUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SonusAppViewModelTest {
    private val isOnboardingCompleted = mockk<IsOnboardingCompletedUseCase>()
    private val completeOnboarding = mockk<CompleteOnboardingUseCase>()
    private val restoreSession = mockk<RestoreSessionUseCase>()
    private val discardArtworkDraft = mockk<DiscardArtworkDraftUseCase>()
    private val updateLibraryWhileVisible = mockk<UpdateLibraryWhileVisibleUseCase>(relaxed = true)
    private val writePendingTypes = mockk<WritePendingTypesWhileVisibleUseCase>(relaxed = true)
    private val observeTheme = mockk<ObserveThemeUseCase>()
    private val themes = MutableSharedFlow<ThemePreference>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observeTheme() } returns themes
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        SonusAppViewModel(
            isOnboardingCompleted,
            completeOnboarding,
            restoreSession,
            discardArtworkDraft,
            updateLibraryWhileVisible,
            writePendingTypes,
            observeTheme,
        )

    private fun viewModelWith(restoration: OperationResult<Unit>): SonusAppViewModel {
        coEvery { isOnboardingCompleted() } returns true
        coEvery { restoreSession() } returns restoration
        return viewModel()
    }

    @Test
    fun `resolves the onboarding destination on a fresh install`() =
        runTest {
            // Arrange (Escenario 5)
            coEvery { isOnboardingCompleted() } returns false

            // Act
            val vm = viewModel()

            // Assert
            assertThat(vm.startDestination.value).isEqualTo(StartDestinationUiState.Onboarding)
        }

    @Test
    fun `resolves the library destination when the onboarding was completed`() =
        runTest {
            // Arrange (Escenario 3)
            coEvery { isOnboardingCompleted() } returns true

            // Act
            val vm = viewModel()

            // Assert
            assertThat(vm.startDestination.value).isEqualTo(StartDestinationUiState.Library)
        }

    @Test
    fun `tells no theme when it is still being read`() =
        runTest {
            // Arrange (US-039 RN-06): the start destination is already known

            // Act
            val vm = viewModelWith(OperationResult.Success(Unit))

            // Assert
            assertThat(vm.startDestination.value).isEqualTo(StartDestinationUiState.Library)
            assertThat(vm.theme.value).isNull()
        }

    @Test
    fun `tells the new theme when the chosen one changes`() =
        runTest {
            // Arrange (US-039 Scenario 1)
            val vm = viewModelWith(OperationResult.Success(Unit))

            // Act
            themes.emit(ThemePreference.SYSTEM)
            val initial = vm.theme.value
            themes.emit(ThemePreference.DARK)
            val changed = vm.theme.value

            // Assert
            assertThat(listOf(initial, changed)).containsExactly(ThemePreference.SYSTEM, ThemePreference.DARK).inOrder()
        }

    @Test
    fun `completeOnboarding emits the CompleteOnboarding command`() =
        runTest {
            // Arrange (Escenario 1/4)
            coEvery { isOnboardingCompleted() } returns false
            coEvery { completeOnboarding(SettingsCommand.CompleteOnboarding) } returns OperationResult.Success(Unit)
            val vm = viewModel()

            // Act
            vm.completeOnboarding()

            // Assert
            coVerify { completeOnboarding(SettingsCommand.CompleteOnboarding) }
        }

    @Test
    fun `attends a touch on the notification only once when it arrives before the graph`() =
        runTest {
            // Arrange
            val vm = viewModelWith(OperationResult.Success(Unit))

            // Act
            repeat(3) { vm.requestPlayer() }

            // Assert
            vm.playerRequests.test {
                awaitItem()
                expectNoEvents()
            }
            vm.playerRequests.test { expectNoEvents() }
        }

    @Test
    fun `tells each time that the session is lost when the app is shown and nothing can be restored`() =
        runTest {
            // Arrange
            val vm = viewModelWith(OperationResult.Failure(DomainError.NoActiveSession))

            var lostCount = 0
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.lostSessions.collect { lostCount++ } }

            // Act
            vm.onVisible()
            runCurrent()
            vm.onVisible()
            runCurrent()

            // Assert
            assertThat(lostCount).isEqualTo(2)
        }

    @Test
    fun `restores the session and tells nothing when the app is shown`() =
        runTest {
            // Arrange
            val vm = viewModelWith(OperationResult.Success(Unit))

            // Act
            vm.onVisible()

            // Assert
            coVerify(exactly = 1) { restoreSession() }
            vm.lostSessions.test { expectNoEvents() }
        }

    @Test
    fun `tells that there is a session only when the restoration ends`() =
        runTest {
            // Arrange
            val restoration = CompletableDeferred<OperationResult<Unit>>()
            val vm = viewModelWith(OperationResult.Success(Unit))
            coEvery { restoreSession() } coAnswers { restoration.await() }
            val answer = async { vm.hasSession() }
            runCurrent()
            val wasAnswered = answer.isCompleted

            // Act
            restoration.complete(OperationResult.Success(Unit))
            val hasSession = answer.await()

            // Assert
            assertThat(wasAnswered).isFalse()
            assertThat(hasSession).isTrue()
        }

    @Test
    fun `forgets the image chosen in a form that is gone when the app is opened anew`() {
        // Arrange (US-043 RN-14)
        coEvery { discardArtworkDraft() } returns Unit
        val vm = viewModelWith(OperationResult.Success(Unit))

        // Act
        vm.onOpenedAnew()

        // Assert
        coVerify(exactly = 1) { discardArtworkDraft() }
    }

    @Test
    fun `keeps the library up to date only until it is hidden when the app is shown`() =
        runTest {
            // Arrange (US-044 RN-01)
            val vm = viewModelWith(OperationResult.Success(Unit))

            // Act
            vm.onVisible()
            vm.onHidden()

            // Assert
            verifyOrder {
                updateLibraryWhileVisible(isVisible = true)
                updateLibraryWhileVisible(isVisible = false)
            }
        }

    @Test
    fun `has the pending types written when the app is shown`() =
        runTest {
            // Arrange (US-046 RN-05)
            val vm = viewModelWith(OperationResult.Success(Unit))

            // Act
            vm.onVisible()
            vm.onHidden()

            // Assert
            verifyOrder {
                writePendingTypes(isVisible = true)
                writePendingTypes(isVisible = false)
            }
        }
}
