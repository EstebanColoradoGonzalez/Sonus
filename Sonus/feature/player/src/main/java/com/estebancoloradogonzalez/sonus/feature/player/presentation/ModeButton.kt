package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

/**
 * Button that shows and changes a playback mode (US-018/US-019). When the mode is active, its [symbol] is
 * highlighted and has a dot below, so it never depends on the color alone. Screen readers announce the name of the
 * [state] as the state of the button, also when it changes.
 */
@Composable
internal fun ModeButton(
    description: String,
    state: ModeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    symbol: @Composable BoxScope.() -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            modifier.semantics {
                contentDescription = description
                stateDescription = state.name
            },
    ) {
        val color = if (state.isActive) MaterialTheme.colorScheme.primary else LocalContentColor.current
        // The button already announces what the marks mean.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides color) { symbol() }
            if (state.isActive) {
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
