package com.estebancoloradogonzalez.sonus.navigation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class SonusRouteTest {
    @Test
    fun `is main only when it is the library, the settings or their source folders`() {
        // Arrange
        val routes =
            listOf(
                SonusRoute.ONBOARDING,
                SonusRoute.SOURCE_FOLDERS,
                SonusRoute.SCAN,
                SonusRoute.LIBRARY,
                SonusRoute.SETTINGS,
                SonusRoute.SETTINGS_SOURCE_FOLDERS,
                SonusRoute.PLAYER,
                SonusRoute.QUEUE,
                null,
            )

        // Act
        val mainRoutes = routes.filter { SonusRoute.isMain(it) }

        // Assert
        assertThat(mainRoutes)
            .containsExactly(SonusRoute.LIBRARY, SonusRoute.SETTINGS, SonusRoute.SETTINGS_SOURCE_FOLDERS)
    }
}
