package com.estebancoloradogonzalez.sonus.navigation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PlayerRequestOutcomeTest {
    private val sessionRoutes =
        listOf(
            SonusRoute.LIBRARY,
            SonusRoute.SETTINGS,
            SonusRoute.SETTINGS_SOURCE_FOLDERS,
            SonusRoute.PLAYER,
            SonusRoute.QUEUE,
        )

    private fun resolveAll(
        routes: List<String>,
        hasSession: Boolean = true,
        isScanOverlayVisible: Boolean = false,
    ) = routes.map { resolvePlayerRequest(it, hasSession, isScanOverlayVisible) }

    @Test
    fun `opens the player only from the main screens when there is a session`() {
        // Arrange
        val routes = sessionRoutes

        // Act
        val outcomes = resolveAll(routes)

        // Assert
        assertThat(outcomes)
            .containsExactly(
                PlayerRequestOutcome.OPEN_PLAYER,
                PlayerRequestOutcome.OPEN_PLAYER,
                PlayerRequestOutcome.OPEN_PLAYER,
                PlayerRequestOutcome.STAY,
                PlayerRequestOutcome.RETURN_TO_PLAYER,
            ).inOrder()
    }

    @Test
    fun `stays on the form of a track when there is a session and when there is none`() {
        // Arrange
        val routes = listOf(SonusRoute.EDIT_TRACK)

        // Act
        val outcomes = listOf(true, false).flatMap { resolveAll(routes, hasSession = it) }

        // Assert
        assertThat(outcomes).containsExactly(PlayerRequestOutcome.STAY, PlayerRequestOutcome.STAY)
    }

    @Test
    fun `stays on the main screens when the scan overlay covers them`() {
        // Arrange
        val routes = listOf(SonusRoute.LIBRARY, SonusRoute.SETTINGS, SonusRoute.SETTINGS_SOURCE_FOLDERS)

        // Act
        val outcomes = resolveAll(routes, isScanOverlayVisible = true)

        // Assert
        assertThat(outcomes.distinct()).containsExactly(PlayerRequestOutcome.STAY)
    }

    @Test
    fun `leaves the queue for the player when a scan runs behind it`() {
        // Arrange
        val route = SonusRoute.QUEUE

        // Act
        val outcome = resolvePlayerRequest(route, hasSession = true, isScanOverlayVisible = true)

        // Assert
        assertThat(outcome).isEqualTo(PlayerRequestOutcome.RETURN_TO_PLAYER)
    }

    @Test
    fun `leads to the library from any screen when the session is gone`() {
        // Arrange
        val routes = sessionRoutes

        // Act
        val outcomes = resolveAll(routes, hasSession = false)

        // Assert
        assertThat(outcomes.distinct()).containsExactly(PlayerRequestOutcome.RETURN_TO_LIBRARY)
    }
}
