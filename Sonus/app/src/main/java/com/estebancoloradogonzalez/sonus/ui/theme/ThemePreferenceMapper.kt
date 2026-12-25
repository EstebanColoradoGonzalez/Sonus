package com.estebancoloradogonzalez.sonus.ui.theme

import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference

/** Whether the visible theme is the dark one, given the theme of the phone (US-039 Scenario 2). */
internal fun ThemePreference.isDark(isSystemDark: Boolean): Boolean =
    when (this) {
        ThemePreference.SYSTEM -> isSystemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
