package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.feature.player.R

private val BUTTON_SIZE = 48.dp
private val PROGRESS_HEIGHT = 2.dp

/**
 * Bar with the current track, its progress, play/pause and next (US-023). Touching it anywhere else opens the full
 * player. It keeps itself above the system navigation area.
 */
@Composable
fun MiniPlayerBar(
    state: MiniPlayerUiState,
    actions: MiniPlayerActions,
    modifier: Modifier = Modifier,
) {
    val title = state.title ?: stringResource(R.string.player_no_title)
    val artistName = state.artistName ?: stringResource(R.string.player_no_artist)
    val description = stringResource(R.string.mini_player_open, title, artistName)
    // Without the keyboard: the bar must not ride on it while it closes.
    val insets =
        WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier =
                Modifier
                    .windowInsetsPadding(insets)
                    .clickable(role = Role.Button, onClick = actions.onOpenPlayer)
                    .semantics { contentDescription = description },
        ) {
            MiniPlayerProgress(progress = state.progress)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackInitial(title = state.title)
                TrackTexts(title = title, artistName = artistName, modifier = Modifier.weight(1f))
                PlayPauseButton(
                    action = state.toggleAction,
                    onClick = actions.onTogglePlayPause,
                    size = BUTTON_SIZE,
                    glyphStyle = MaterialTheme.typography.titleLarge,
                )
                NextButton(isEnabled = state.isNextEnabled, onClick = actions.onSkipToNext)
            }
        }
    }
}

/** Only informative: it takes no gestures and is not announced (US-023 RN-03). Its height is always kept. */
@Composable
private fun MiniPlayerProgress(progress: Float?) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(PROGRESS_HEIGHT)
                .clearAndSetSemantics {},
    ) {
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(PROGRESS_HEIGHT),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun TrackInitial(title: String?) {
    Surface(
        modifier =
            Modifier
                .size(BUTTON_SIZE)
                .clearAndSetSemantics {},
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = title.toTrackInitial(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** The bar already announces both texts. */
@Composable
private fun TrackTexts(
    title: String,
    artistName: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.clearAndSetSemantics {}) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = artistName,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** While disabled it still takes the touch, which would otherwise reach the bar and open the full player. */
@Composable
private fun NextButton(
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.pointerInput(Unit) { detectTapGestures {} }) {
        SecondaryButton(
            glyph = stringResource(R.string.player_glyph_next),
            description = stringResource(R.string.player_action_next),
            enabled = isEnabled,
            onClick = onClick,
            size = BUTTON_SIZE,
        )
    }
}
