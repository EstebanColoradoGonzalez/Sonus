package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeScanStateEmitter
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DismissScanResultUseCaseTest {
    private suspend fun stateAfterDismissing(state: ScanState): ScanState {
        val emitter = FakeScanStateEmitter()
        emitter.update(state)
        DismissScanResultUseCase(emitter)()
        return emitter.state.value
    }

    @Test
    fun `forgets the result when the scan has ended`() =
        runTest {
            // Arrange
            val finished = ScanState.Finished(ScanSummary(added = 1, purged = 0, unsupported = 0, orphanDimsPurged = 0))
            val aborted = ScanState.Aborted(DomainError.PermissionRevoked)

            // Act
            val states = listOf(finished, aborted).map { stateAfterDismissing(it) }

            // Assert
            assertThat(states).containsExactly(ScanState.Idle, ScanState.Idle)
        }

    @Test
    fun `changes nothing when a scan is in progress`() =
        runTest {
            // Arrange
            val scanning = ScanState.Scanning(processed = 3, total = 9)

            // Act
            val state = stateAfterDismissing(scanning)

            // Assert
            assertThat(state).isEqualTo(scanning)
        }
}
