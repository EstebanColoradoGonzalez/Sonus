package com.estebancoloradogonzalez.sonus.feature.library.presentation.scan

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ScanProgressUiStateTest {
    @Test
    fun `covers the screen when it has any phase to show`() {
        // Act
        val visible = ScanProgressPhase.entries.filter { ScanProgressUiState(phase = it).isVisible }

        // Assert
        assertThat(visible).containsExactly(
            ScanProgressPhase.SCANNING,
            ScanProgressPhase.SYNCING,
            ScanProgressPhase.FINISHED,
            ScanProgressPhase.ABORTED,
        )
    }
}
