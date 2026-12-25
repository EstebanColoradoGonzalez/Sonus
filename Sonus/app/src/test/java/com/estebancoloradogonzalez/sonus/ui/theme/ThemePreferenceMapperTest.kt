package com.estebancoloradogonzalez.sonus.ui.theme

import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ThemePreferenceMapperTest {
    @Test
    fun `follows the phone only when the theme is the one of the system`() {
        // Arrange
        val themes = listOf(ThemePreference.SYSTEM, ThemePreference.LIGHT, ThemePreference.DARK)

        // Act
        val onLightPhone = themes.map { it.isDark(isSystemDark = false) }
        val onDarkPhone = themes.map { it.isDark(isSystemDark = true) }

        // Assert
        assertThat(onLightPhone).containsExactly(false, false, true).inOrder()
        assertThat(onDarkPhone).containsExactly(true, false, true).inOrder()
    }
}
