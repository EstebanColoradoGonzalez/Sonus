package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.estebancoloradogonzalez.sonus.feature.library.presentation.delete.DeleteFileDialog
import com.estebancoloradogonzalez.sonus.feature.library.presentation.delete.DeleteFileViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.AddToPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.CreatePlaylistCommand
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.CreatePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.DeletePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.PlaylistDialogs
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RemoveFromPlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.RenamePlaylistViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist.ReorderPlaylistViewModel

/**
 * Library navigation screen (US-010, `TRG-NAV-01`). Presents the taxonomic dimensions as tabs
 * (Escenario 1), drills Genre → Artist → Album → Tracks (Escenario 4/5/6), renders sentinel groups
 * with localized labels (Escenario 8), flags `UNSUPPORTED` tracks as non-playable (Escenario 9) and
 * shows informative empty states without errors (Escenario 10/11). Inside an album, tapping a track
 * starts playback and navigates to the full player (US-013 Escenario 1); an empty playable context
 * surfaces a non-blocking snackbar (Scenario 9). An album can also be played shuffled (US-019). Adding a
 * track to the queue stays here and shows a notice, which replaces the previous one (US-020). The playlists
 * have their own tab, where they are created (US-032), renamed (US-033), deleted (US-037) and opened, and any track
 * can be added to them (US-034), taken out of them (US-035) and moved within them (US-036). The file of any track
 * can be deleted from the device (US-038). The system
 * back button navigates up the hierarchy before leaving. The list rows and their label helpers live in
 * `LibraryRows.kt`.
 */
@Composable
fun LibraryScreen(
    onNavigateToSourceFolders: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    onEditTrack: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val createPlaylistViewModel: CreatePlaylistViewModel = hiltViewModel()
    val renamePlaylistViewModel: RenamePlaylistViewModel = hiltViewModel()
    val deletePlaylistViewModel: DeletePlaylistViewModel = hiltViewModel()
    val addToPlaylistViewModel: AddToPlaylistViewModel = hiltViewModel()
    val removeFromPlaylistViewModel: RemoveFromPlaylistViewModel = hiltViewModel()
    val reorderPlaylistViewModel: ReorderPlaylistViewModel = hiltViewModel()
    val deleteFileViewModel: DeleteFileViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var savedPlaylist by rememberSaveable(stateSaver = PLAYLIST_SAVER) { mutableStateOf(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val events =
        rememberLibraryEvents(
            viewModel,
            createPlaylistViewModel,
            renamePlaylistViewModel,
            deletePlaylistViewModel,
            addToPlaylistViewModel,
            removeFromPlaylistViewModel,
            reorderPlaylistViewModel,
            deleteFileViewModel,
        )

    LibraryEventsEffect(events, snackbarHostState, onNavigateToPlayer, onPlaylistSaved = { savedPlaylist = it })

    BackHandler(enabled = uiState.canNavigateUp) {
        viewModel.onCommand(LibraryCommand.NavigateUp)
    }

    LibraryScaffold(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        onCommand = viewModel::onCommand,
        onNavigateToSourceFolders = onNavigateToSourceFolders,
        trackActions =
            trackActions(addToPlaylistViewModel, onEditTrack, removeFromPlaylistViewModel, deleteFileViewModel),
        reorder = rememberPlaylistReorder(reorderPlaylistViewModel, uiState.reorderablePlaylist),
        onNewPlaylist = { createPlaylistViewModel.onCommand(CreatePlaylistCommand.Open()) },
        playlistList = { content ->
            PlaylistList(
                content = content,
                savedPlaylist = savedPlaylist,
                onRevealed = { savedPlaylist = null },
                actions = playlistActions(viewModel, renamePlaylistViewModel, deletePlaylistViewModel),
            )
        },
    )

    PlaylistDialogs(addToPlaylistViewModel, createPlaylistViewModel, renamePlaylistViewModel, deletePlaylistViewModel)
    DeleteFileDialog(deleteFileViewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongParameterList") // The state, and every way out of the screen.
private fun LibraryScaffold(
    uiState: LibraryUiState,
    snackbarHostState: SnackbarHostState,
    onCommand: (LibraryCommand) -> Unit,
    onNavigateToSourceFolders: () -> Unit,
    trackActions: TrackActions,
    reorder: PlaylistReorder,
    onNewPlaylist: () -> Unit,
    playlistList: @Composable (LibraryContent.Playlists) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.library_title)) },
                actions = {
                    TextButton(onClick = onNavigateToSourceFolders) {
                        Text(text = stringResource(R.string.library_manage_folders))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            DimensionTabs(
                selected = uiState.selectedDimension,
                onSelect = { onCommand(LibraryCommand.SelectDimension(it)) },
            )
            SearchField(
                query = uiState.textFilter,
                onQueryChange = { onCommand(LibraryCommand.SetTextFilter(it)) },
                onClear = { onCommand(LibraryCommand.ClearTextFilter) },
            )
            SortSelector(
                activeSort = uiState.activeSort,
                onSelect = { onCommand(LibraryCommand.SetSort(it)) },
            )
            if (uiState.canNavigateUp) {
                Breadcrumb(
                    node = uiState.currentNode,
                    onNavigateUp = { onCommand(LibraryCommand.NavigateUp) },
                )
            }
            uiState.shuffleSource?.let { source ->
                ShuffleButton(onClick = { onCommand(LibraryCommand.Shuffle(source)) })
            }
            if (uiState.canCreatePlaylist) {
                TextButton(onClick = onNewPlaylist, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(text = stringResource(R.string.library_new_playlist))
                }
            }
            LibraryBody(uiState, onCommand, trackActions, reorder, playlistList)
        }
    }
}

@Composable
private fun DimensionTabs(
    selected: BrowseDimension,
    onSelect: (BrowseDimension) -> Unit,
) {
    val selectedIndex = BrowseDimension.entries.indexOf(selected)
    ScrollableTabRow(selectedTabIndex = selectedIndex) {
        BrowseDimension.entries.forEach { dimension ->
            Tab(
                selected = dimension == selected,
                onClick = { onSelect(dimension) },
                text = { Text(text = stringResource(dimension.labelRes())) },
            )
        }
    }
}

@Composable
private fun Breadcrumb(
    node: LibraryNode,
    onNavigateUp: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onNavigateUp) {
            Text(text = "‹ " + stringResource(R.string.library_back))
        }
        Text(
            text = node.breadcrumbTitle(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun LibraryBody(
    uiState: LibraryUiState,
    onCommand: (LibraryCommand) -> Unit,
    trackActions: TrackActions,
    reorder: PlaylistReorder,
    playlistList: @Composable (LibraryContent.Playlists) -> Unit,
) {
    val content = uiState.content
    when {
        uiState.isLoading || uiState.isContentPending -> LoadingBody()
        content.isEmpty -> EmptyBody(uiState = uiState)
        content is LibraryContent.Playlists -> playlistList(content)
        content is LibraryContent.PlaylistTracks ->
            PlaylistTrackList(content, uiState.currentNode, reorder, onCommand, trackActions)
        else ->
            ContentList(
                content = content,
                onCommand = onCommand,
                trackActions = trackActions,
                node = uiState.currentNode,
            )
    }
}

@Composable
private fun LoadingBody() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyBody(uiState: LibraryUiState) {
    val message =
        when {
            uiState.isSearchActive -> stringResource(R.string.library_search_empty)
            uiState.isCatalogEmpty && uiState.selectedDimension != BrowseDimension.PLAYLISTS ->
                stringResource(R.string.library_empty_catalog)
            else -> stringResource(uiState.content.emptyMessageRes())
        }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LibraryNode.breadcrumbTitle(): String =
    when (this) {
        is LibraryNode.Root -> stringResource(dimension.labelRes())
        is LibraryNode.GenreArtists -> genreName.orLabel(R.string.library_no_genre)
        is LibraryNode.ArtistAlbums -> artistName.orLabel(R.string.library_no_artist)
        is LibraryNode.AlbumTracks -> albumName.orLabel(R.string.library_no_album)
        is LibraryNode.PlaylistTracks -> playlistName
    }

private fun BrowseDimension.labelRes(): Int =
    when (this) {
        BrowseDimension.MUSIC -> R.string.library_tab_music
        BrowseDimension.PODCASTS -> R.string.library_tab_podcasts
        BrowseDimension.GENRES -> R.string.library_tab_genres
        BrowseDimension.ARTISTS -> R.string.library_tab_artists
        BrowseDimension.ALBUMS -> R.string.library_tab_albums
        BrowseDimension.PLAYLISTS -> R.string.library_tab_playlists
    }

private fun LibraryContent.emptyMessageRes(): Int =
    when (this) {
        is LibraryContent.Genres -> R.string.library_empty_genres
        is LibraryContent.Artists -> R.string.library_empty_artists
        is LibraryContent.Albums -> R.string.library_empty_albums
        is LibraryContent.Playlists -> R.string.library_empty_playlists
        is LibraryContent.Tracks -> R.string.library_empty_tracks
        is LibraryContent.PlaylistTracks -> R.string.library_empty_playlist
    }
