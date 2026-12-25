package com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings

import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference

/** State of the settings (US-039). [theme] is the option shown as chosen, or null until it is known. */
data class SettingsUiState(
    val theme: ThemePreference? = null,
)
