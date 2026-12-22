package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.feature.player.R

/**
 * Full player screen (US-013 Escenario 1). Reached automatically when playback starts; shows the
 * current track's artwork placeholder, title, artist/album and the engine status. Transport controls
 * arrive in US-014+; Slice A is observe-only (`TRG-OBS-01`).
 */
@Composable
fun FullPlayerScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    FullPlayerScaffold(
        state = state,
        onTogglePlayPause = viewModel::onTogglePlayPause,
        modifier = modifier,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullPlayerScaffold(
    state: NowPlayingState,
    onTogglePlayPause: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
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
            )
        },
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
            ArtworkPlaceholder(title = state.currentTrack?.title)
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
            PlayPauseButton(status = state.status, onClick = onTogglePlayPause)
        }
    }
}

/**
 * Central play/pause control (US-014, `TRG-PLAY-02`). The glyph mirrors the observable
 * [PlaybackStatus]: `⏸` while playing/preparing, `▶` while paused. Shown only when there is an active
 * session — in `IDLE`/`STOPPED`/`ERROR` there is nothing to toggle (Escenario 4), so it is hidden.
 */
@Composable
private fun PlayPauseButton(
    status: PlaybackStatus,
    onClick: () -> Unit,
) {
    val glyph = playPauseGlyph(status) ?: return
    val description = stringResource(playPauseDescription(status))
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

private fun playPauseGlyph(status: PlaybackStatus): String? =
    when (status) {
        PlaybackStatus.PLAYING, PlaybackStatus.PREPARING -> "⏸"
        PlaybackStatus.PAUSED -> "▶"
        PlaybackStatus.IDLE, PlaybackStatus.STOPPED, PlaybackStatus.ERROR -> null
    }

private fun playPauseDescription(status: PlaybackStatus): Int =
    when (status) {
        PlaybackStatus.PLAYING, PlaybackStatus.PREPARING -> R.string.player_action_pause
        else -> R.string.player_action_play
    }

@Composable
private fun ArtworkPlaceholder(title: String?) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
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
        PlaybackStatus.STOPPED -> R.string.player_status_stopped
        PlaybackStatus.ERROR -> R.string.player_status_error
    }
