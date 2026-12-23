package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.feature.player.R

/**
 * Repeat control (US-018, `TRG-PLAY-07`): each tap advances the mode. Repeating one track is told apart from the
 * whole queue by a "1".
 */
@Composable
internal fun RepeatButton(
    mode: RepeatMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModeButton(
        description = stringResource(R.string.player_action_repeat),
        state = ModeState(stringResource(repeatModeLabel(mode)), isActive = mode != RepeatMode.OFF),
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.player_glyph_repeat),
            style = MaterialTheme.typography.headlineSmall,
        )
        if (mode == RepeatMode.ONE) {
            Text(
                text = stringResource(R.string.player_glyph_repeat_one),
                style = MaterialTheme.typography.labelSmall,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 8.dp),
            )
        }
    }
}

private fun repeatModeLabel(mode: RepeatMode): Int =
    when (mode) {
        RepeatMode.OFF -> R.string.player_repeat_off
        RepeatMode.ALL -> R.string.player_repeat_all
        RepeatMode.ONE -> R.string.player_repeat_one
    }
