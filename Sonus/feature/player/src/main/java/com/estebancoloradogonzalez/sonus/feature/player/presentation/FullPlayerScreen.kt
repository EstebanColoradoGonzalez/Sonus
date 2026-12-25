package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.artwork
import com.estebancoloradogonzalez.sonus.core.domain.model.toSkipControls
import com.estebancoloradogonzalez.sonus.core.domain.model.toToggleAction
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkFrame
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkImage
import com.estebancoloradogonzalez.sonus.feature.player.R

private val SECONDARY_CONTROL_SIZE = 48.dp

/**
 * Full player screen (US-013 Escenario 1). Reached automatically when playback starts; shows the
 * current track's artwork (US-040), title, artist/album, the engine status, the progress bar (US-016) and
 * the transport controls (US-014/US-015/US-017/US-018/US-019). [notices] are shared with the screens it opens from,
 * so one that appears while it opens is seen here too (US-027).
 */
@Composable
fun FullPlayerScreen(
    onNavigateBack: () -> Unit,
    onNavigateToQueue: () -> Unit,
    notices: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val seekBar by viewModel.seekBar.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            PlayerTopBar(
                hasSession = state.status.hasSession(),
                onNavigateBack = onNavigateBack,
                onNavigateToQueue = onNavigateToQueue,
            )
        },
        snackbarHost = { SnackbarHost(notices) },
    ) { innerPadding ->
        if (state.isRestoring) {
            // Neither data nor controls, and nothing that says there is no session (US-030 RN-09).
            return@Scaffold
        }
        FullPlayerContent(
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
            modifier = Modifier.padding(innerPadding),
        )
    }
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
private fun FullPlayerContent(
    state: NowPlayingState,
    seekBar: SeekBarUiState?,
    actions: TransportActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Takes the height left by the controls, so they fit on short screens.
        BoxWithConstraints(modifier = Modifier.weight(1f, fill = false)) {
            // With no height left, it would take the whole width behind the texts and the controls.
            if (maxHeight > 0.dp) {
                ArtworkImage(
                    artwork = state.currentTrack?.artwork?.toArtworkKey(),
                    name = state.currentTrack?.title,
                    frame = ArtworkFrame.COVER,
                    modifier = Modifier.aspectRatio(1f),
                )
            }
        }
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
        PlayPauseButton(
            action = state.status.toToggleAction(),
            onClick = actions.onTogglePlayPause,
            size = 72.dp,
        )
        SecondaryButton(
            glyph = stringResource(R.string.player_glyph_next),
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
        PlaybackStatus.INTERRUPTED -> R.string.player_status_interrupted
        PlaybackStatus.PAUSED -> R.string.player_status_paused
        PlaybackStatus.STOPPED, PlaybackStatus.QUEUE_ENDED -> R.string.player_status_stopped
        PlaybackStatus.ERROR -> R.string.player_status_error
    }
