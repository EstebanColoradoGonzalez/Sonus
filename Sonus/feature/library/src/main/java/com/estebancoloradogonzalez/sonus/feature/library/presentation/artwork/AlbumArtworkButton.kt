package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Changes or removes the artwork of the album on screen, if [albumId] is one (US-043 Scenarios 4 and 5). */
@Composable
internal fun AlbumArtworkButton(
    albumId: Long?,
    viewModel: AlbumArtworkViewModel,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(viewModel, albumId) { viewModel.onCommand(AlbumArtworkCommand.ShowAlbum(albumId)) }
    if (albumId == null) {
        return
    }
    val uiState by viewModel.uiState.collectAsState()
    var isMenuOpen by remember { mutableStateOf(false) }
    // Without an image, the Listener closed the picker, and nothing is asked (Scenario 9).
    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            uri?.let { viewModel.onCommand(AlbumArtworkCommand.UseImage(it.toString())) }
        }
    LaunchedEffect(viewModel, picker) {
        viewModel.imageRequests.collect { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
    }

    fun choose(command: AlbumArtworkCommand) {
        isMenuOpen = false
        viewModel.onCommand(command)
    }

    Box(modifier = modifier.padding(horizontal = 8.dp)) {
        TextButton(onClick = { isMenuOpen = true }) {
            Text(text = stringResource(R.string.library_album_artwork))
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.album_artwork_choose)) },
                onClick = { choose(AlbumArtworkCommand.ChooseImage) },
            )
            if (uiState.hasArtwork) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.album_artwork_remove)) },
                    onClick = { choose(AlbumArtworkCommand.Remove) },
                )
            }
        }
    }
}
