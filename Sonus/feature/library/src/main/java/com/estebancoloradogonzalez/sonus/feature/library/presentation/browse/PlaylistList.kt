package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Room under the last playlist, so that the notice that it was saved does not cover it. */
private val NOTICE_HEIGHT = 80.dp

/** Keeps the playlist that the list has to show when the screen turns. */
internal val PLAYLIST_SAVER: Saver<PlaylistView?, Any> =
    listSaver(
        save = { playlist -> playlist?.let { listOf(it.id, it.name, it.trackCount) }.orEmpty() },
        restore = { (id, name, trackCount) -> PlaylistView(id as Long, name as String, trackCount as Int) },
    )

/**
 * The playlists, with their name, how many tracks they have and their options (US-033, US-037). Tapping one opens it
 * (US-034 Scenario 8). It goes to the one just created or renamed as soon as it is in the list like that, and again
 * when the keyboard of the dialog leaves: the mini player comes back then, and the list gets shorter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistList(
    content: LibraryContent.Playlists,
    savedPlaylist: PlaylistView?,
    onRevealed: () -> Unit,
    actions: PlaylistActions,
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
                modifier = Modifier.clickable { actions.onOpen(playlist) },
                headlineContent = { Text(text = playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val trackCount = playlistTrackCount(playlist.trackCount)
                        Text(text = stringResource(R.string.library_playlist_opens, trackCount))
                        PlaylistOptionsMenu(
                            name = playlist.name,
                            onRename = { actions.onRename(playlist) },
                            onDelete = { actions.onDelete(playlist) },
                        )
                    }
                },
            )
            HorizontalDivider()
        }
    }
}

/**
 * How many tracks a playlist has (US-034 RN-11). It is not a plural resource: its form would depend on the language of
 * the phone, and the texts are only in Spanish.
 */
@Composable
internal fun playlistTrackCount(count: Int): String =
    if (count == 1) {
        stringResource(R.string.library_playlist_one_track)
    } else {
        stringResource(R.string.library_item_count, count)
    }
