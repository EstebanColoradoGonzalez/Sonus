package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.sonus.feature.player.R

/** Shuffle control (US-019, `TRG-PLAY-08`): each tap turns it on or off. */
@Composable
internal fun ShuffleButton(
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stateName = stringResource(if (isEnabled) R.string.player_shuffle_on else R.string.player_shuffle_off)
    ModeButton(
        description = stringResource(R.string.player_action_shuffle),
        state = ModeState(stateName, isActive = isEnabled),
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(painter = painterResource(R.drawable.ic_shuffle), contentDescription = null)
    }
}
