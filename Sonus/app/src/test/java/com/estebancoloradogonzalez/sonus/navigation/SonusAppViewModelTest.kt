package com.estebancoloradogonzalez.sonus.navigation

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CompleteOnboardingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.IsOnboardingCompletedUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RestoreSessionUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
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

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SonusAppViewModel(isOnboardingCompleted, completeOnboarding, restoreSession)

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
}
