package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SettingsDao
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.port.SettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Room-backed implementation of [SettingsRepository] (blueprint §3, C-03; contrato §2.6). */
class SettingsRepositoryImpl
    @Inject
    constructor(
        private val dao: SettingsDao,
    ) : SettingsRepository {
        override suspend fun completeOnboarding(): OperationResult<Unit> =
            try {
                dao.markOnboardingCompleted()
                OperationResult.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Storage failure captured at the border: mapped to a typed error as a value (P1);
                // the operation is idempotent and retriable, so callers degrade gracefully (P3).
                OperationResult.Failure(DomainError.SettingsPersistenceFailed)
            }

        override suspend fun isOnboardingCompleted(): Boolean = dao.isOnboardingCompleted() ?: false

        override fun observeTheme(): Flow<OperationResult<ThemePreference>> =
            dao
                .observeChanges()
                .map { readTheme() }
                .catch { error ->
                    if (error !is SQLiteException) throw error
                    emit(OperationResult.Failure(DomainError.SettingsPersistenceFailed))
                }
                .distinctUntilChanged()

        /** Each read is captured on its own, so a failed one does not end the observation (US-039 RN-07). */
        @Suppress("SwallowedException") // Translated to a value at this border (principle P1).
        private suspend fun readTheme(): OperationResult<ThemePreference> =
            try {
                OperationResult.Success(dao.themePreference() ?: ThemePreference.SYSTEM)
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.SettingsPersistenceFailed)
            } catch (error: IllegalArgumentException) {
                // The stored name is not one of the known themes.
                OperationResult.Failure(DomainError.SettingsPersistenceFailed)
            }

        @Suppress("SwallowedException") // Translated to a value at this border (principle P1).
        override suspend fun setTheme(theme: ThemePreference): OperationResult<Unit> =
            try {
                if (dao.setThemePreference(theme) > 0) {
                    OperationResult.Success(Unit)
                } else {
                    // Without the singleton row nothing was saved, although the update did not fail.
                    OperationResult.Failure(DomainError.SettingsPersistenceFailed)
                }
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.SettingsPersistenceFailed)
            }
    }
