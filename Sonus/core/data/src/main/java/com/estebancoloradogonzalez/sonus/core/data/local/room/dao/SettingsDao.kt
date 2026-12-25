package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import androidx.room.Dao
import androidx.room.Query
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

/** Room DAO for the `app_settings` singleton (blueprint §3, C-03; contrato §2.6). */
@Dao
interface SettingsDao {
    /** The onboarding switch, or null if the singleton row is missing (treated as `false` upstream). */
    @Query("SELECT onboardingCompleted FROM app_settings WHERE id = 1")
    suspend fun isOnboardingCompleted(): Boolean?

    /**
     * Marks the onboarding as completed on the singleton (`TRG-CFG-02`). Idempotent by construction:
     * an `UPDATE ... = 1` leaves an already-`true` row unchanged (Escenario 2).
     */
    @Query("UPDATE app_settings SET onboardingCompleted = 1 WHERE id = 1")
    suspend fun markOnboardingCompleted()

    /**
     * Emits now and after each change of the settings, whatever its value: it only tells when to read them again.
     * Unlike an observed value, it does not end when that value cannot be read (US-039 RN-07).
     */
    @Query("SELECT COUNT(*) FROM app_settings")
    fun observeChanges(): Flow<Int>

    /** The saved theme, or null if the singleton row is missing. Fails if the stored name is not a known one. */
    @Query("SELECT themePreference FROM app_settings WHERE id = 1")
    suspend fun themePreference(): ThemePreference?

    /** Saves [theme] (`TRG-CFG-01`) and returns how many rows changed: 0 if the singleton row is missing. */
    @Query("UPDATE app_settings SET themePreference = :theme WHERE id = 1")
    suspend fun setThemePreference(theme: ThemePreference): Int
}
