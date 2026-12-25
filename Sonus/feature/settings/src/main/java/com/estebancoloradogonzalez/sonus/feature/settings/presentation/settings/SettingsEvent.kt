package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

/** One-shot notices of the settings (US-039), kept out of [SettingsUiState]. */
sealed interface SettingsEvent {
    /** The theme could not be saved, so the previous one is kept (Scenario 6). */
    data object NotifyThemeNotSaved : SettingsEvent
}
