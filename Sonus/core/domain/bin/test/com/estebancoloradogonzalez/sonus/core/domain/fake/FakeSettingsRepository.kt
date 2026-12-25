package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.port.SettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory fake of [SettingsRepository] preserving its contract (fakes over mocks for ports —
 * coding-standards §5.3). Marking is idempotent; [failOnComplete] simulates the storage failure of
 * Escenario 6. [failOnSetTheme] and [themeRead] simulate the ones of the theme (US-039). Holds no business rule.
 */
class FakeSettingsRepository(
    initialCompleted: Boolean = false,
    private val failOnComplete: Boolean = false,
    initialTheme: OperationResult<ThemePreference> = OperationResult.Success(ThemePreference.SYSTEM),
    private val failOnSetTheme: Boolean = false,
) : SettingsRepository {
    var onboardingCompleted: Boolean = initialCompleted
        private set

    var completeCallCount: Int = 0
        private set

    /** What reading the theme gives: tests change it to simulate a change or a failed read. */
    val themeRead = MutableStateFlow(initialTheme)

    /** Every theme asked to be saved, in order. */
    val themeWrites = mutableListOf<ThemePreference>()

    override suspend fun completeOnboarding(): OperationResult<Unit> {
        completeCallCount++
        if (failOnComplete) return OperationResult.Failure(DomainError.SettingsPersistenceFailed)
        onboardingCompleted = true
        return OperationResult.Success(Unit)
    }

    override suspend fun isOnboardingCompleted(): Boolean = onboardingCompleted

    override fun observeTheme(): Flow<OperationResult<ThemePreference>> = themeRead

    override suspend fun setTheme(theme: ThemePreference): OperationResult<Unit> {
        themeWrites += theme
        if (failOnSetTheme) return OperationResult.Failure(DomainError.SettingsPersistenceFailed)
        themeRead.value = OperationResult.Success(theme)
        return OperationResult.Success(Unit)
    }
}
