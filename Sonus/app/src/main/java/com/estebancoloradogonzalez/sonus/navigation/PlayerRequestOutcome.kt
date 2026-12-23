package com.estebancoloradogonzalez.sonus.navigation

/** Where touching the playback notification leads (US-025 RN-05). */
internal enum class PlayerRequestOutcome {
    /** Nothing changes: the full player, or the scan overlay, is already shown. */
    STAY,

    /** The full player opens over the current screen. */
    OPEN_PLAYER,

    /** The full player is right under the queue. */
    RETURN_TO_PLAYER,

    /** The session no longer exists: only the library is left. */
    RETURN_TO_LIBRARY,
}

/** Resolves a touch received while the screen at [route] is shown. */
internal fun resolvePlayerRequest(
    route: String?,
    hasSession: Boolean,
    isScanOverlayVisible: Boolean,
): PlayerRequestOutcome =
    when {
        // The overlay only covers the main screens.
        isScanOverlayVisible && SonusRoute.isMain(route) -> PlayerRequestOutcome.STAY
        !hasSession -> PlayerRequestOutcome.RETURN_TO_LIBRARY
        route == SonusRoute.QUEUE -> PlayerRequestOutcome.RETURN_TO_PLAYER
        SonusRoute.isMain(route) -> PlayerRequestOutcome.OPEN_PLAYER
        else -> PlayerRequestOutcome.STAY
    }
