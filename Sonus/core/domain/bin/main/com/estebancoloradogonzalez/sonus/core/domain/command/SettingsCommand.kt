package com.estebancoloradogonzalez.sonus.core.domain.command

import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference

/**
 * System-configuration intentions of the Listener (channel C1). Mirror of the `TRG-CFG-*` triggers
 * (interfaces_contract §2.6).
 */
sealed interface SettingsCommand {
    /**
     * Choose how the app looks (`TRG-CFG-01`, US-039). It only takes effect once [theme] is saved.
     */
    data class SetTheme(
        val theme: ThemePreference,
    ) : SettingsCommand

    /**
     * Close the first-run flow marking `AppSettings.onboardingCompleted = true` (`TRG-CFG-02`).
     * Carries no parameters and is idempotent: re-emitting it once already completed is a no-op.
     */
    data object CompleteOnboarding : SettingsCommand
}
