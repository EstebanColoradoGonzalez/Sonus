package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Port for the durable system configuration singleton `AppSettings` (contrato §2.6, blueprint §4).
 * Implemented over Room in `:core:data`; the persistence technology is invisible to the domain.
 */
interface SettingsRepository {
    /**
     * Persist `onboardingCompleted = true` closing the first-run flow (`TRG-CFG-02`). Idempotent:
     * marking it when already `true` is a no-op. A persistence failure is returned as a typed
     * [OperationResult.Failure] (P1), never thrown across the boundary.
     */
    suspend fun completeOnboarding(): OperationResult<Unit>

    /** Whether the first-run flow was already completed; `false` on a fresh install (§6.1). */
    suspend fun isOnboardingCompleted(): Boolean

    /**
     * The saved theme now and after each change (US-039). A read that fails is emitted as a typed
     * [OperationResult.Failure] and does not end the flow: the next change is read again.
     */
    fun observeTheme(): Flow<OperationResult<ThemePreference>>

    /** Save [theme] (`TRG-CFG-01`). If it fails, the previous one is kept and the failure is returned. */
    suspend fun setTheme(theme: ThemePreference): OperationResult<Unit>
}
