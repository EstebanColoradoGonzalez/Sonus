package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeScanScheduler
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeScanStateEmitter
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class RescanLibraryUseCaseTest {
    @Test
    fun `enqueues an INCREMENTAL scan by default when no mode is given`() =
        runTest {
            // Arrange (US-007 AC1) — habitual manual re-scan defaults to the efficient mode.
            val scheduler = FakeScanScheduler()
            val useCase = RescanLibraryUseCase(scheduler, FakeScanStateEmitter())

            // Act
            useCase()

            // Assert
            assertThat(scheduler.enqueuedModes).containsExactly(ScanMode.INCREMENTAL)
            assertThat(scheduler.cancelCount).isEqualTo(0)
        }

    @Test
    fun `enqueues a FULL scan when the FULL mode is requested`() =
        runTest {
            // Arrange (US-007 AC1) — the Listener may request a total reconstruction.
            val scheduler = FakeScanScheduler()
            val useCase = RescanLibraryUseCase(scheduler, FakeScanStateEmitter())

            // Act
            useCase(ScanMode.FULL)

            // Assert
            assertThat(scheduler.enqueuedModes).containsExactly(ScanMode.FULL)
        }

    @Test
    fun `tells the progress right away when the scan has not started yet`() =
        runTest {
            // Arrange (US-044 RN-04)
            val emitter = FakeScanStateEmitter()

            // Act
            RescanLibraryUseCase(FakeScanScheduler(), emitter)()

            // Assert
            assertThat(emitter.emissions).containsExactly(ScanState.Scanning(processed = 0, total = null))
        }

    @Test
    fun `leaves the progress as it is when a scan is already running`() =
        runTest {
            // Arrange
            val emitter = FakeScanStateEmitter()
            emitter.update(ScanState.Scanning(processed = 3, total = 9))

            // Act
            RescanLibraryUseCase(FakeScanScheduler(), emitter)()

            // Assert
            assertThat(emitter.state.value).isEqualTo(ScanState.Scanning(processed = 3, total = 9))
        }
}
