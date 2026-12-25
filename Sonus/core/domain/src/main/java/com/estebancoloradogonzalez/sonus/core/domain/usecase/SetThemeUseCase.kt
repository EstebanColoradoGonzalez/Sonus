package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.SettingsCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.SettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Saves the theme the Listener chose (`TRG-CFG-01`, US-039). The one already saved is not written again (RN-05),
 * unless the saved one cannot be read: then any choice is written, even the one shown as chosen (RN-07).
 */
class SetThemeUseCase
    @Inject
    constructor(
        private val repository: SettingsRepository,
    ) {
        suspend operator fun invoke(command: SettingsCommand.SetTheme): OperationResult<Unit> =
            if (repository.observeTheme().first() == OperationResult.Success(command.theme)) {
                OperationResult.Success(Unit)
            } else {
                repository.setTheme(command.theme)
            }
    }
