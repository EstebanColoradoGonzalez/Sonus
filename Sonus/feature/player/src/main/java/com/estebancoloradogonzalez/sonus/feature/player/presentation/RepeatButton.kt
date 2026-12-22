package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.feature.player.R

/**
 * Repeat control (US-018, `TRG-PLAY-07`): each tap advances the mode. The active modes are told apart by a dot,
 * and one track also by a "1", so the mode never depends on the color alone. Screen readers announce the mode as
 * the state of the button, also when it changes.
 */
@Composable
internal fun RepeatButton(
    mode: RepeatMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.player_action_repeat)
    val modeName = stringResource(repeatModeLabel(mode))
    val isActive = mode != RepeatMode.OFF
    val color = if (isActive) MaterialTheme.colorScheme.primary else LocalContentColor.current
    IconButton(
        onClick = onClick,
        modifier =
            modifier.semantics {
                contentDescription = description
                stateDescription = modeName
            },
    ) {
        // The button already announces what the marks mean.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.player_glyph_repeat),
                color = color,
                style = MaterialTheme.typography.headlineSmall,
            )
            if (mode == RepeatMode.ONE) {
                Text(
                    text = stringResource(R.string.player_glyph_repeat_one),
                    color = color,
                    style = MaterialTheme.typography.labelSmall,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 8.dp),
                )
            }
            if (isActive) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .size(4.dp)
                            .background(color, CircleShape),
                )
            }
        }
    }
}

private fun repeatModeLabel(mode: RepeatMode): Int =
    when (mode) {
        RepeatMode.OFF -> R.string.player_repeat_off
        RepeatMode.ALL -> R.string.player_repeat_all
        RepeatMode.ONE -> R.string.player_repeat_one
    }
