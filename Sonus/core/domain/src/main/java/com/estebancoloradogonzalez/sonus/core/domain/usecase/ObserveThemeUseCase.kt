package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.port.SettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Observes the theme the app must follow (US-039): the saved one, or [ThemePreference.SYSTEM] while the saved one
 * cannot be read (RN-07).
 */
class ObserveThemeUseCase
    @Inject
    constructor(
        private val repository: SettingsRepository,
    ) {
        operator fun invoke(): Flow<ThemePreference> =
            repository
                .observeTheme()
                .map { result ->
                    when (result) {
                        is OperationResult.Success -> result.data
                        is OperationResult.Failure -> ThemePreference.SYSTEM
                    }
                }.distinctUntilChanged()
    }
