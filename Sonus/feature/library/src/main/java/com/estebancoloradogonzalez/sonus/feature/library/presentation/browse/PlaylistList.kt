package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/** Room under the last playlist, so that the notice that it was saved does not cover it. */
private val NOTICE_HEIGHT = 80.dp

/** Keeps the playlist that the list has to show when the screen turns. */
internal val PLAYLIST_SAVER: Saver<PlaylistView?, Any> =
    listSaver(
        save = { playlist -> playlist?.let { listOf(it.id, it.name) }.orEmpty() },
        restore = { (id, name) -> PlaylistView(id as Long, name as String) },
    )

/**
 * The playlists, with their name and their options (US-033). They cannot be opened yet, so their rows are not buttons
 * (US-032). It goes to the one just created or renamed as soon as it is in the list like that, and again when the
 * keyboard of the dialog leaves: the mini player comes back then, and the list gets shorter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistList(
    content: LibraryContent.Playlists,
    savedPlaylist: PlaylistView?,
    onRevealed: () -> Unit,
    onRename: (PlaylistView) -> Unit,
) {
    val listState = rememberLazyListState()
    val isKeyboardVisible = WindowInsets.isImeVisible
    LaunchedEffect(content, savedPlaylist, isKeyboardVisible) {
        content.indexOfPlaylist(savedPlaylist)?.let { index ->
            // By the next frame, the list has its new height.
            withFrameNanos { }
            listState.scrollToItem(index)
            if (!isKeyboardVisible) {
                onRevealed()
            }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = NOTICE_HEIGHT),
    ) {
        items(content.items, key = { it.id }) { playlist ->
            ListItem(
                headlineContent = { Text(text = playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingContent = { PlaylistOptionsMenu(name = playlist.name, onRename = { onRename(playlist) }) },
            )
            HorizontalDivider()
        }
    }
}
