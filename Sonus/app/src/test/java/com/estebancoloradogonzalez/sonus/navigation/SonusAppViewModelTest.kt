package com.estebancoloradogonzalez.sonus.navigation

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CompleteOnboardingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.IsOnboardingCompletedUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveNowPlayingUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SonusAppViewModelTest {
    private val isOnboardingCompleted = mockk<IsOnboardingCompletedUseCase>()
    private val completeOnboarding = mockk<CompleteOnboardingUseCase>()
    private val observeNowPlaying = mockk<ObserveNowPlayingUseCase>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SonusAppViewModel(isOnboardingCompleted, completeOnboarding, observeNowPlaying)

    private fun viewModelWith(status: PlaybackStatus): SonusAppViewModel {
        coEvery { isOnboardingCompleted() } returns true
        every { observeNowPlaying() } returns flowOf(NowPlayingState.IDLE.copy(status = status))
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
            val vm = viewModelWith(PlaybackStatus.PLAYING)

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
    fun `reports the lost session only the first time when the system restores the screens`() =
        runTest {
            // Arrange
            val vm = viewModelWith(PlaybackStatus.IDLE)

            // Act
            val answers = List(2) { vm.hasLostSession() }

            // Assert
            assertThat(answers).containsExactly(true, false).inOrder()
        }

    @Test
    fun `reports no lost session when it is still alive, even stopped`() =
        runTest {
            // Arrange
            val vm = viewModelWith(PlaybackStatus.STOPPED)

            // Act
            val isLost = vm.hasLostSession()

            // Assert
            assertThat(isLost).isFalse()
        }
}
