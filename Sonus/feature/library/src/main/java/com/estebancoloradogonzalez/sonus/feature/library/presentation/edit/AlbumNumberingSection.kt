package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumNumbering
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.feature.library.R

/** The other tracks of the album written in the form, and the first number that they leave free (US-042). */
@Composable
internal fun AlbumNumberingSection(
    uiState: EditTrackUiState,
    onCommand: (EditTrackCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbering = uiState.shownNumbering ?: return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (numbering.otherTracks.isEmpty()) {
            Text(text = stringResource(R.string.edit_track_album_first))
        } else {
            AlbumTracks(numbering, uiState, onCommand)
        }
        uiState.offeredNumber?.let { number ->
            OutlinedButton(
                onClick = { onCommand(EditTrackCommand.UseFreeNumber) },
                enabled = uiState.canUseOfferedNumber,
            ) {
                Text(text = stringResource(R.string.edit_track_use_number, number))
            }
        }
    }
}

@Composable
private fun AlbumTracks(
    numbering: AlbumNumbering,
    uiState: EditTrackUiState,
    onCommand: (EditTrackCommand) -> Unit,
) {
    Text(
        text = stringResource(R.string.edit_track_album_others, numbering.album.name),
        style = MaterialTheme.typography.labelLarge,
    )
    uiState.visibleAlbumTracks.forEach { track ->
        Text(
            text = track.label(),
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (uiState.canFoldAlbumTracks) {
        TextButton(onClick = { onCommand(EditTrackCommand.ToggleAlbumTracks) }, enabled = !uiState.isSaving) {
            Text(
                text =
                    if (uiState.areAllAlbumTracksShown) {
                        stringResource(R.string.edit_track_album_show_less)
                    } else {
                        stringResource(R.string.edit_track_album_show_all, numbering.otherTracks.size)
                    },
            )
        }
    }
}

/** What the number of the track is for or, when [tracksWithSameNumber] has any, who uses it. It is not an error. */
@Composable
internal fun TrackNumberHelp(tracksWithSameNumber: List<AlbumTrackNumber>) {
    if (tracksWithSameNumber.isEmpty()) {
        Text(text = stringResource(R.string.edit_track_number_help))
    } else {
        Text(
            text =
                tracksWithSameNumber.singleOrNull()?.let {
                    stringResource(R.string.edit_track_number_used_by, it.titleText())
                } ?: stringResource(R.string.edit_track_number_used_by_many, tracksWithSameNumber.size),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun AlbumTrackNumber.label(): String =
    number?.let { stringResource(R.string.edit_track_album_row, it, titleText()) }
        ?: stringResource(R.string.edit_track_album_row_no_number, titleText())

@Composable
private fun AlbumTrackNumber.titleText(): String = title ?: stringResource(R.string.library_no_title)
