package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.estebancoloradogonzalez.sonus.core.domain.port.ScanStateEmitter
import javax.inject.Inject

/**
 * Forgets how the last scan ended once the Listener has seen it, so it is not shown again when the screen is created
 * anew (US-025 RN-05). A scan in progress is left untouched.
 */
class DismissScanResultUseCase
    @Inject
    constructor(
        private val scanStateEmitter: ScanStateEmitter,
    ) {
        suspend operator fun invoke() =
            when (scanStateEmitter.state.value) {
                is ScanState.Finished, is ScanState.Aborted -> scanStateEmitter.update(ScanState.Idle)
                ScanState.Idle, is ScanState.Scanning, ScanState.Syncing -> Unit
            }
    }
