package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkFrame
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkImage
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.toArtworkKey

private val ARTWORK_SIZE = 112.dp

/** The artwork of the track as it would be saved, whole, and what can be done with it (US-043 Scenarios 1 to 3). */
@Composable
internal fun EditTrackArtwork(
    uiState: EditTrackUiState,
    onCommand: (EditTrackCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Without an image, the Listener closed the picker, and nothing changes (Scenario 9).
    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            uri?.let { onCommand(EditTrackCommand.ChooseArtwork(it.toString())) }
        }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val change = uiState.artworkChange
        if (change is ArtworkChange.Replace) {
            ArtworkImage(change.image.bytes, Modifier.size(ARTWORK_SIZE))
        } else {
            val artwork = uiState.original?.artwork.takeIf { change == null }
            ArtworkImage(artwork?.toArtworkKey(), ArtworkFrame.COVER, Modifier.size(ARTWORK_SIZE))
        }
        if (uiState.edited?.areTagsEditable == true) {
            Column {
                TextButton(
                    onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    enabled = uiState.canChangeArtwork,
                ) {
                    Text(text = stringResource(R.string.edit_track_change_artwork))
                }
                if (uiState.hasArtwork) {
                    TextButton(
                        onClick = { onCommand(EditTrackCommand.RemoveArtwork) },
                        enabled = uiState.canChangeArtwork,
                    ) {
                        Text(text = stringResource(R.string.edit_track_remove_artwork))
                    }
                }
            }
        }
    }
}
