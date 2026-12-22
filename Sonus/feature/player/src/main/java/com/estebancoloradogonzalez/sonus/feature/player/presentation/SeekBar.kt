package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.feature.player.R

private val BAR_HEIGHT = 48.dp
private val TRACK_THICKNESS = 4.dp
private val THUMB_RADIUS = 10.dp
private const val DISABLED_ALPHA = 0.38f

/** Steps of a seek, in milliseconds of the track. Nothing moves until [onRelease]. */
internal data class SeekActions(
    val onStart: (Long) -> Unit,
    val onMove: (Long) -> Unit,
    val onRelease: () -> Unit,
    val onCancel: () -> Unit,
)

/**
 * Progress bar of the full player with the elapsed and total times (US-016). Not a Material `Slider`,
 * which reports a gesture cancelled by the system as finished and would seek without the Listener having
 * released the bar (RN-08).
 */
@Composable
internal fun SeekBar(
    state: SeekBarUiState,
    actions: SeekActions,
    modifier: Modifier = Modifier,
) {
    val totalTime = state.totalTime ?: stringResource(R.string.player_unknown_duration)
    Column(modifier = modifier.fillMaxWidth()) {
        SeekTrack(state = state, totalTime = totalTime, actions = actions)
        // The bar already announces both times.
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = state.elapsedTime, style = MaterialTheme.typography.labelMedium)
            Text(text = totalTime, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SeekTrack(
    state: SeekBarUiState,
    totalTime: String,
    actions: SeekActions,
) {
    val description = stringResource(R.string.player_seek_bar)
    val progress = stringResource(R.string.player_seek_progress, state.elapsedTime, totalTime)
    val currentActions by rememberUpdatedState(actions)
    val gestures =
        if (state.isEnabled) {
            Modifier.pointerInput(state.durationMs) { detectSeek(state.durationMs) { currentActions } }
        } else {
            Modifier
        }
    val alpha = if (state.isEnabled) 1f else DISABLED_ALPHA
    val activeColor = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha / 2)
    Canvas(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(BAR_HEIGHT)
                .semantics {
                    contentDescription = description
                    stateDescription = progress
                    progressBarRangeInfo = ProgressBarRangeInfo(state.fraction, 0f..1f)
                    if (state.isEnabled) {
                        setProgress { fraction ->
                            currentActions.onStart((fraction.coerceIn(0f, 1f) * state.durationMs).toLong())
                            currentActions.onRelease()
                            true
                        }
                    } else {
                        disabled()
                    }
                }
                .then(gestures),
    ) {
        drawSeekTrack(state.fraction, activeColor, inactiveColor)
    }
}

/** Covers dragging and tapping: a tap is a drag released where it started. */
private suspend fun PointerInputScope.detectSeek(
    durationMs: Long,
    actions: () -> SeekActions,
) {
    fun positionAt(x: Float): Long {
        val inset = THUMB_RADIUS.toPx()
        val length = (size.width - 2 * inset).coerceAtLeast(1f)
        return (((x - inset) / length).coerceIn(0f, 1f).toDouble() * durationMs).toLong()
    }
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        actions().onStart(positionAt(down.position.x))
        var isReleased = false
        try {
            isReleased =
                drag(down.id) { change ->
                    actions().onMove(positionAt(change.position.x))
                    change.consume()
                }
        } finally {
            // Also reached when the screen goes away with the finger still down.
            if (isReleased) {
                actions().onRelease()
            } else {
                actions().onCancel()
            }
        }
    }
}

private fun DrawScope.drawSeekTrack(
    fraction: Float,
    activeColor: Color,
    inactiveColor: Color,
) {
    val radius = THUMB_RADIUS.toPx()
    val thumb = Offset(radius + (size.width - 2 * radius) * fraction, center.y)
    val thickness = TRACK_THICKNESS.toPx()
    drawLine(inactiveColor, thumb, Offset(size.width - radius, center.y), thickness, StrokeCap.Round)
    drawLine(activeColor, Offset(radius, center.y), thumb, thickness, StrokeCap.Round)
    drawCircle(activeColor, radius, thumb)
}
