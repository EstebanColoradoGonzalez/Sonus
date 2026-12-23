package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.core.domain.model.toToggleAction
import com.estebancoloradogonzalez.sonus.feature.player.R

private val SECONDARY_CONTROL_SIZE = 48.dp

/**
 * Full player screen (US-013 Escenario 1). Reached automatically when playback starts; shows the
 * current track's artwork placeholder, title, artist/album, the engine status, the progress bar (US-016) and
 * the transport controls (US-014/US-015/US-017/US-018/US-019).
 */
@Composable
fun FullPlayerScreen(
    onNavigateBack: () -> Unit,
    onNavigateToQueue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val seekBar by viewModel.seekBar.collectAsState()
    FullPlayerScaffold(
        state = state,
        seekBar = seekBar,
        actions =
            TransportActions(
                onTogglePlayPause = viewModel::onTogglePlayPause,
                onSkipToNext = viewModel::onSkipToNext,
                onSkipToPrevious = viewModel::onSkipToPrevious,
                onStop = viewModel::onStop,
                onCycleRepeatMode = viewModel::onCycleRepeatMode,
                onToggleShuffle = viewModel::onToggleShuffle,
                seek =
                    SeekActions(
                        onStart = viewModel::onSeekStart,
                        onMove = viewModel::onSeekMove,
                        onRelease = viewModel::onSeekRelease,
                        onCancel = viewModel::onSeekCancel,
                    ),
            ),
        modifier = modifier,
        topBar = {
            PlayerTopBar(
                hasSession = state.status.hasSession(),
                onNavigateBack = onNavigateBack,
                onNavigateToQueue = onNavigateToQueue,
            )
        },
    )
}

/** The queue is only reachable with a session (US-021 Scenario 12). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerTopBar(
    hasSession: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToQueue: () -> Unit,
) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.player_title)) },
        navigationIcon = {
            Text(
                text = "‹",
                style = MaterialTheme.typography.headlineMedium,
                modifier =
                    Modifier
                        .clickable(onClick = onNavigateBack)
                        .padding(horizontal = 16.dp),
            )
        },
        actions = {
            if (hasSession) {
                TextButton(onClick = onNavigateToQueue) {
                    Text(text = stringResource(R.string.queue_title))
                }
            }
        },
    )
}

@Composable
private fun FullPlayerScaffold(
    state: NowPlayingState,
    seekBar: SeekBarUiState?,
    actions: TransportActions,
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = topBar,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Takes the height left by the controls, so they fit on short screens.
            ArtworkPlaceholder(
                title = state.currentTrack?.title,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = state.currentTrack?.title ?: stringResource(R.string.player_no_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = trackSubtitle(state),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(statusLabel(state.status)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            seekBar?.let { SeekBar(state = it, actions = actions.seek) }
            TransportControls(state = state, actions = actions)
            SecondaryControls(state = state, actions = actions)
        }
    }
}

/** What the transport controls relay to the engine. */
private data class TransportActions(
    val onTogglePlayPause: () -> Unit,
    val onSkipToNext: () -> Unit,
    val onSkipToPrevious: () -> Unit,
    val onStop: () -> Unit,
    val onCycleRepeatMode: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val seek: SeekActions,
)

/**
 * Transport row (US-014/US-015): previous, play/pause and next. The skip buttons keep the row balanced
 * around the central control, whose space is kept when it is hidden.
 */
@Composable
private fun TransportControls(
    state: NowPlayingState,
    actions: TransportActions,
) {
    val skipControls = state.status.toSkipControls(state.repeatMode, state.canContinueQueue) ?: return
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecondaryButton(
            glyph = "⏮",
            description = stringResource(R.string.player_action_previous),
            enabled = skipControls.isPreviousEnabled,
            onClick = actions.onSkipToPrevious,
        )
        Box(modifier = Modifier.size(72.dp)) {
            PlayPauseButton(status = state.status, onClick = actions.onTogglePlayPause)
        }
        SecondaryButton(
            glyph = "⏭",
            description = stringResource(R.string.player_action_next),
            enabled = skipControls.isNextEnabled,
            onClick = actions.onSkipToNext,
        )
    }
}

/**
 * Row below the transport one, with smaller buttons: stop (US-017) in the center, shuffle (US-019) at its left and
 * repeat (US-018) at its right. Hidden without a session.
 */
@Composable
private fun SecondaryControls(
    state: NowPlayingState,
    actions: TransportActions,
) {
    if (!state.status.hasSession()) {
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShuffleButton(
            isEnabled = state.shuffleEnabled,
            onClick = actions.onToggleShuffle,
            modifier = Modifier.size(SECONDARY_CONTROL_SIZE),
        )
        SecondaryButton(
            glyph = stringResource(R.string.player_glyph_stop),
            description = stringResource(R.string.player_action_stop),
            enabled = state.status.canStop(),
            onClick = actions.onStop,
            size = SECONDARY_CONTROL_SIZE,
        )
        RepeatButton(
            mode = state.repeatMode,
            onClick = actions.onCycleRepeatMode,
            modifier = Modifier.size(SECONDARY_CONTROL_SIZE),
        )
    }
}

@Composable
private fun SecondaryButton(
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
 * Central play/pause control (US-014, `TRG-PLAY-02`). The glyph mirrors the observable
 * [PlaybackStatus]: `⏸` while playing/preparing, `▶` while paused or stopped. Hidden when there is nothing to
 * toggle (Scenario 4), as resolved by [toToggleAction].
 */
@Composable
private fun PlayPauseButton(
    status: PlaybackStatus,
    onClick: () -> Unit,
) {
    val (glyph, description) =
        when (status.toToggleAction()) {
            ToggleAction.PAUSE -> "⏸" to stringResource(R.string.player_action_pause)
            ToggleAction.PLAY -> "▶" to stringResource(R.string.player_action_play)
            ToggleAction.NONE -> return
        }
    FilledIconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(72.dp)
                .semantics { contentDescription = description },
    ) {
        Text(text = glyph, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun ArtworkPlaceholder(
    title: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = (title?.take(1) ?: "♪").uppercase(),
                style = MaterialTheme.typography.displayMedium,
            )
        }
    }
}

@Composable
private fun trackSubtitle(state: NowPlayingState): String {
    val track = state.currentTrack ?: return stringResource(R.string.player_no_artist)
    val artist = track.artistName.ifBlank { stringResource(R.string.player_no_artist) }
    val album = track.albumName.ifBlank { stringResource(R.string.player_no_album) }
    return "$artist · $album"
}

private fun statusLabel(status: PlaybackStatus): Int =
    when (status) {
        PlaybackStatus.IDLE -> R.string.player_status_idle
        PlaybackStatus.PREPARING -> R.string.player_status_preparing
        PlaybackStatus.PLAYING -> R.string.player_status_playing
        PlaybackStatus.PAUSED -> R.string.player_status_paused
        PlaybackStatus.STOPPED, PlaybackStatus.QUEUE_ENDED -> R.string.player_status_stopped
        PlaybackStatus.ERROR -> R.string.player_status_error
    }
