package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkReport
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedReason
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkImage
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.orLabel

private val ARTWORK_SIZE = 160.dp

/** What is asked before changing the artwork of an album, how it goes, and the tracks left as they were (US-043). */
@Composable
internal fun AlbumArtworkDialogs(viewModel: AlbumArtworkViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val confirmation = uiState.confirmation
    when (val progress = uiState.progress) {
        is AlbumArtworkState.Saving -> ProgressDialog(progress, viewModel::onCommand)
        is AlbumArtworkState.Finished -> ResultDialog(progress.report, viewModel::onCommand)
        AlbumArtworkState.Idle ->
            if (confirmation != null) {
                ConfirmationDialog(confirmation, viewModel::onCommand)
            }
    }
}

@Composable
private fun ConfirmationDialog(
    confirmation: AlbumArtworkConfirmation,
    onCommand: (AlbumArtworkCommand) -> Unit,
) {
    val change = confirmation.change
    val confirmRes =
        when (change) {
            is ArtworkChange.Replace -> R.string.album_artwork_change_confirm
            ArtworkChange.Remove -> R.string.album_artwork_remove_confirm
        }
    AlertDialog(
        onDismissRequest = { onCommand(AlbumArtworkCommand.Cancel) },
        title = { Text(text = confirmationTitle(change, confirmation.plan.targets.size)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (change is ArtworkChange.Replace) {
                    ArtworkImage(
                        encoded = change.image.bytes,
                        modifier = Modifier.size(ARTWORK_SIZE).align(Alignment.CenterHorizontally),
                    )
                }
                Text(text = stringResource(R.string.album_artwork_consequences))
                confirmation.plan.trackInPlayer?.let { track ->
                    val title = track.title.orLabel(R.string.library_no_title)
                    Text(text = stringResource(R.string.album_artwork_in_player, title))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCommand(AlbumArtworkCommand.Confirm) }) {
                Text(text = stringResource(confirmRes))
            }
        },
        dismissButton = {
            TextButton(onClick = { onCommand(AlbumArtworkCommand.Cancel) }) {
                Text(text = stringResource(R.string.album_artwork_cancel))
            }
        },
    )
}

/** They are not plural resources, for the same reason as the count of the playlists (`playlistTrackCount`). */
@Composable
private fun confirmationTitle(
    change: ArtworkChange,
    count: Int,
): String =
    when (change) {
        is ArtworkChange.Replace ->
            if (count == 1) {
                stringResource(R.string.album_artwork_change_one_title)
            } else {
                stringResource(R.string.album_artwork_change_title, count)
            }
        ArtworkChange.Remove ->
            if (count == 1) {
                stringResource(R.string.album_artwork_remove_one_title)
            } else {
                stringResource(R.string.album_artwork_remove_title, count)
            }
    }

/** Only its button closes it: neither touching outside nor going back does. */
@Composable
private fun ProgressDialog(
    progress: AlbumArtworkState.Saving,
    onCommand: (AlbumArtworkCommand) -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.album_artwork_saving, progress.current, progress.total),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                LinearProgressIndicator(
                    progress = { progress.current.toFloat() / progress.total },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCommand(AlbumArtworkCommand.Stop) }, enabled = !progress.isStopping) {
                Text(text = stringResource(R.string.album_artwork_stop))
            }
        },
    )
}

@Composable
private fun ResultDialog(
    report: AlbumArtworkReport,
    onCommand: (AlbumArtworkCommand) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onCommand(AlbumArtworkCommand.DismissResult) },
        title = { Text(text = stringResource(report.titleRes(), report.changed, report.total)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(report.unchanged, key = { it.trackId }) { track ->
                    Column {
                        Text(text = track.title.orLabel(R.string.library_no_title))
                        Text(
                            text = stringResource(track.reason.labelRes()),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCommand(AlbumArtworkCommand.DismissResult) }) {
                Text(text = stringResource(R.string.album_artwork_understood))
            }
        },
    )
}

/** The verb goes with the tracks that were changed, and the noun with all of them. */
@StringRes
internal fun AlbumArtworkReport.titleRes(): Int =
    if (changed == 1) {
        if (total == 1) R.string.album_artwork_result_one_of_one else R.string.album_artwork_result_one
    } else {
        if (total == 1) R.string.album_artwork_result_of_one else R.string.album_artwork_result
    }

@StringRes
private fun UnchangedReason.labelRes(): Int =
    when (this) {
        UnchangedReason.IN_PLAYER -> R.string.album_artwork_reason_in_player
        UnchangedReason.UNPLAYABLE -> R.string.album_artwork_reason_unplayable
        UnchangedReason.FORMAT_NOT_EDITABLE -> R.string.album_artwork_reason_format
        UnchangedReason.NO_PERMISSION -> R.string.album_artwork_reason_permission
        UnchangedReason.STORAGE_FULL -> R.string.album_artwork_reason_storage_full
        UnchangedReason.GONE -> R.string.album_artwork_reason_gone
        UnchangedReason.NOT_SAVED -> R.string.album_artwork_reason_not_saved
        UnchangedReason.NOT_REACHED -> R.string.album_artwork_reason_not_reached
    }
