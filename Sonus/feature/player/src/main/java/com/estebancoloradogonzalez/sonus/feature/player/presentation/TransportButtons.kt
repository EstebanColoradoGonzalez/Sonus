package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.feature.player.R

/** Transport button without background, shared by the full player and the mini-player. */
@Composable
internal fun SecondaryButton(
    glyph: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp = 56.dp,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .size(size)
                .semantics { contentDescription = description },
    ) {
        Text(text = glyph, style = MaterialTheme.typography.headlineSmall)
    }
}

/**
 * Central play/pause control (US-014, `TRG-PLAY-02`), shared by the full player and the mini-player: `⏸` while
 * playing/preparing, `▶` while paused or stopped. When there is nothing to toggle (Scenario 4) it is hidden, but
 * its space is kept.
 */
@Composable
internal fun PlayPauseButton(
    action: ToggleAction,
    onClick: () -> Unit,
    size: Dp,
    glyphStyle: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    Box(modifier = Modifier.size(size)) {
        val (glyph, description) =
            when (action) {
                ToggleAction.PAUSE ->
                    stringResource(R.string.player_glyph_pause) to stringResource(R.string.player_action_pause)
                ToggleAction.PLAY ->
                    stringResource(R.string.player_glyph_play) to stringResource(R.string.player_action_play)
                ToggleAction.NONE -> return@Box
            }
        FilledIconButton(
            onClick = onClick,
            modifier =
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = description },
        ) {
            Text(text = glyph, style = glyphStyle)
        }
    }
}
