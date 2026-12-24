package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.feature.library.R

/** Free-text search field of the library screen (US-011). A trailing clear button appears when the
 * field holds text. Called from `LibraryScreen`; the debounce lives in the ViewModel (contract §4.1). */
@Composable
internal fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        placeholder = { Text(text = stringResource(R.string.library_search_hint)) },
        singleLine = true,
        trailingIcon = {
            if (query.isNotEmpty()) {
                TextButton(onClick = onClear) {
                    Text(text = stringResource(R.string.library_search_clear))
                }
            }
        },
    )
}

/** Sort-criterion selector of the library screen (US-012). A button shows the active criterion and
 * opens a menu with the six options, the active one flagged with a check. Called from `LibraryScreen`;
 * the criterion lives in the ViewModel and is never persisted (CT-02). */
@Composable
internal fun SortSelector(
    activeSort: TrackSort,
    onSelect: (TrackSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(
        modifier =
            Modifier
                .wrapContentSize(Alignment.TopStart)
                .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        TextButton(onClick = { expanded = true }) {
            Text(text = stringResource(R.string.library_sort_button, stringResource(activeSort.labelRes())))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TrackSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(sort.labelRes())) },
                    onClick = {
                        expanded = false
                        onSelect(sort)
                    },
                    trailingIcon = {
                        if (sort == activeSort) {
                            Text(text = "✓")
                        }
                    },
                )
            }
        }
    }
}

private fun TrackSort.labelRes(): Int =
    when (this) {
        TrackSort.TITLE_ASC -> R.string.library_sort_title_asc
        TrackSort.TITLE_DESC -> R.string.library_sort_title_desc
        TrackSort.ALBUM_ASC -> R.string.library_sort_album_asc
        TrackSort.ARTIST_ASC -> R.string.library_sort_artist_asc
        TrackSort.DATE_ADDED_DESC -> R.string.library_sort_date_added_desc
        TrackSort.TRACK_NUMBER_ASC -> R.string.library_sort_track_number_asc
    }

/**
 * Renders the current navigation level as a virtualized list (US-010). Called from `LibraryScreen`.
 * When browsing inside an album or a playlist ([playbackSource] non-null), tapping a track starts playback from
 * that context (US-013 Scenario 1, US-034 Scenario 10); in the flat/search track lists rows are not playable in
 * Slice A. Every list of tracks lets add them to the queue (US-020 Scenario 4) or to a playlist (US-034 Scenario 1)
 * and correct them (US-031 RN-01).
 */
@Composable
internal fun ContentList(
    content: LibraryContent,
    onCommand: (LibraryCommand) -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onEditTrack: (Long) -> Unit,
    playbackSource: PlaybackSource?,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        when (content) {
            is LibraryContent.Genres ->
                items(content.items, key = { it.id }) { genre ->
                    GenreRow(genre = genre, onClick = { onCommand(LibraryCommand.OpenGenre(genre)) })
                    HorizontalDivider()
                }
            is LibraryContent.Artists ->
                items(content.items, key = { it.id }) { artist ->
                    ArtistRow(artist = artist, onClick = { onCommand(LibraryCommand.OpenArtist(artist)) })
                    HorizontalDivider()
                }
            is LibraryContent.Albums ->
                items(content.items, key = { it.id }) { album ->
                    AlbumRow(album = album, onClick = { onCommand(LibraryCommand.OpenAlbum(album)) })
                    HorizontalDivider()
                }
            // They have their own list, which keeps its own place.
            is LibraryContent.Playlists -> Unit
            is LibraryContent.TrackList ->
                items(content.items, key = { it.id }) { track ->
                    TrackRow(
                        track = track,
                        onPlay =
                            playbackSource?.let { source ->
                                { onCommand(LibraryCommand.PlayTrack(track.id, source)) }
                            },
                        onEnqueue = { mode -> onCommand(LibraryCommand.Enqueue(track.id, mode)) },
                        onAddToPlaylist = { onAddToPlaylist(track.id) },
                        onEdit = { onEditTrack(track.id) },
                    )
                    HorizontalDivider()
                }
        }
    }
}

@Composable
private fun GenreRow(
    genre: GenreView,
    onClick: () -> Unit,
) {
    ListItem(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        headlineContent = { Text(text = genre.name.orLabel(R.string.library_no_genre)) },
        trailingContent = { Text(text = stringResource(R.string.library_item_count, genre.trackCount) + "  ›") },
    )
}

@Composable
private fun ArtistRow(
    artist: ArtistView,
    onClick: () -> Unit,
) {
    ListItem(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        headlineContent = { Text(text = artist.name.orLabel(R.string.library_no_artist)) },
        trailingContent = { Text(text = stringResource(R.string.library_item_count, artist.trackCount) + "  ›") },
    )
}

@Composable
private fun AlbumRow(
    album: AlbumView,
    onClick: () -> Unit,
) {
    ListItem(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        leadingContent = { ArtworkPlaceholder(name = album.name.orLabel(R.string.library_no_album)) },
        headlineContent = { Text(text = album.name.orLabel(R.string.library_no_album)) },
        supportingContent = { Text(text = album.artistName.orLabel(R.string.library_no_artist)) },
        trailingContent = { Text(text = stringResource(R.string.library_item_count, album.trackCount) + "  ›") },
    )
}

@Composable
private fun TrackRow(
    track: TrackView,
    onPlay: (() -> Unit)?,
    onEnqueue: (EnqueueMode) -> Unit,
    onAddToPlaylist: () -> Unit,
    onEdit: () -> Unit,
) {
    val title = track.title.orLabel(R.string.library_no_title)
    val playable = onPlay != null && track.availability == TrackAvailability.AVAILABLE
    ListItem(
        modifier =
            if (playable) {
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPlay!!)
            } else {
                Modifier.fillMaxWidth()
            },
        headlineContent = { Text(text = title) },
        supportingContent = {
            Text(
                text =
                    track.artistName.orLabel(R.string.library_no_artist) + " · " +
                        track.albumName.orLabel(R.string.library_no_album),
            )
        },
        trailingContent = {
            when (track.availability) {
                TrackAvailability.AVAILABLE -> TrackOptionsMenu(title, onEnqueue, onAddToPlaylist, onEdit)
                TrackAvailability.UNSUPPORTED ->
                    Text(
                        text = stringResource(R.string.library_track_unsupported),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                TrackAvailability.MISSING -> Unit
            }
        },
    )
}

@Composable
private fun ArtworkPlaceholder(name: String) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Resolves a blank/absent dimension name to its localized "Sin …" label (Invariant 4). */
@Composable
internal fun String?.orLabel(labelRes: Int): String = if (this.isNullOrBlank()) stringResource(labelRes) else this
