package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.core.domain.model.artwork
import com.estebancoloradogonzalez.sonus.core.domain.model.toSkipControls
import com.estebancoloradogonzalez.sonus.core.domain.model.toToggleAction

/**
 * What the mini-player shows (US-023). [title] and [artistName] are `null` when unknown, and [artwork] when the track
 * has none (US-040). [progress] goes from 0 to 1 and is `null` when the duration is unknown.
 */
data class MiniPlayerUiState(
    val title: String?,
    val artistName: String?,
    val artwork: ArtworkSource?,
    val progress: Float?,
    val toggleAction: ToggleAction,
    val isNextEnabled: Boolean,
)

/**
 * Mini-player for this state, or `null` when there is no session and it must not be shown. It has no rules of its
 * own: session, buttons and progress are resolved as in the full player (US-023 RN-02).
 */
fun NowPlayingState.toMiniPlayerUiState(): MiniPlayerUiState? {
    if (!status.hasSession()) {
        return null
    }
    return MiniPlayerUiState(
        title = currentTrack?.title?.ifBlank { null },
        artistName = currentTrack?.artistName?.ifBlank { null },
        artwork = currentTrack?.artwork,
        progress = toSeekBarUiState()?.takeIf { it.durationMs > 0 }?.fraction,
        toggleAction = status.toToggleAction(),
        isNextEnabled = status.toSkipControls(repeatMode, canContinueQueue)?.isNextEnabled == true,
    )
}
