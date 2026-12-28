package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveCatalogEmptyUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveLibraryUpdateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Drives the library navigation screen (US-010/US-011/US-012). Holds the taxonomic navigation
 * back-stack, the free-text filter and the sort criterion. The filter is debounced (~280 ms, contract
 * §4.1) to avoid a query per keystroke over large catalogs ([RNF-01]); clearing it restores the view
 * immediately (no debounce). The sort criterion is applied immediately (no debounce, US-012). The
 * current node, the debounced filter and the sort are combined and observed via [flatMapLatest], so
 * switching level, typing or reordering cancels the previous query and any catalog mutation re-emits
 * automatically. When the filter is active the content is always a track list scoped by the node's
 * taxonomy (Escenario 4). Holds no business rule nor I/O — every query is delegated to a use case;
 * neither the term nor the sort is ever persisted (CT-02 / [RNF-07]).
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class LibraryViewModel
    @Inject
    constructor(
        private val browseCatalog: BrowseCatalogUseCase,
        private val dimensions: DimensionUseCases,
        private val queue: QueueUseCases,
        observeCatalogEmpty: ObserveCatalogEmptyUseCase,
        observeLibraryUpdate: ObserveLibraryUpdateUseCase,
    ) : ViewModel() {
        private val backStack = MutableStateFlow<List<LibraryNode>>(listOf(LibraryNode.Root(BrowseDimension.INITIAL)))

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        /** One order over the queue at a time: a track added right after playing an album goes to its queue. */
        private val queueOrders = Mutex()

        private val searchInput = MutableStateFlow("")

        private val activeSort = MutableStateFlow(TrackSort.TITLE_ASC)

        private val debouncedFilter: Flow<String?> =
            searchInput
                .debounce { input -> if (input.isBlank()) IMMEDIATE_MS else SEARCH_DEBOUNCE_MS }
                .map { it.trim().ifBlank { null } }
                .distinctUntilChanged()

        /** What is shown, with the level it belongs to and its order. */
        private val contentFlow: Flow<Triple<LibraryNode, ContentOrder, LibraryContent>> =
            combine(backStack, debouncedFilter, activeSort) { stack, filter, sort ->
                stack.last() to ContentOrder(filter, sort)
            }.flatMapLatest { (node, order) ->
                contentFor(node, order.textFilter, order.sort).map { Triple(node, order, it) }
            }

        /** Whether the library is empty, and whether it is being updated by itself meanwhile. */
        private val catalogFlow: Flow<Pair<Boolean, Boolean>> =
            combine(observeCatalogEmpty(), observeLibraryUpdate()) { isEmpty, update ->
                isEmpty to (isEmpty && update.isUpdating)
            }.distinctUntilChanged()

        val uiState: StateFlow<LibraryUiState> =
            combine(
                backStack,
                searchInput,
                activeSort,
                contentFlow,
                catalogFlow,
            ) { stack, input, sort, (contentNode, contentOrder, content), (isCatalogEmpty, isUpdating) ->
                LibraryUiState(
                    backStack = stack,
                    content = content,
                    isCatalogEmpty = isCatalogEmpty,
                    isLoading = false,
                    textFilter = input,
                    activeSort = sort,
                    contentNode = contentNode,
                    contentOrder = contentOrder,
                    isUpdating = isUpdating,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = LibraryUiState(),
            )

        fun onCommand(command: LibraryCommand) =
            when (command) {
                is LibraryCommand.SelectDimension -> selectDimension(command)
                is LibraryCommand.OpenGenre -> push(LibraryNode.GenreArtists(command.genre.id, command.genre.name))
                is LibraryCommand.OpenArtist -> push(LibraryNode.ArtistAlbums(command.artist.id, command.artist.name))
                is LibraryCommand.OpenAlbum -> push(LibraryNode.AlbumTracks(command.album.id, command.album.name))
                is LibraryCommand.OpenPlaylist ->
                    push(LibraryNode.PlaylistTracks(command.playlist.id, command.playlist.name))
                LibraryCommand.NavigateUp -> navigateUp()
                is LibraryCommand.SetTextFilter -> setTextFilter(command.query)
                LibraryCommand.ClearTextFilter -> setTextFilter("")
                is LibraryCommand.SetSort -> activeSort.value = command.sort
                is LibraryCommand.PlayTrack -> play(command.source, startTrackId = command.trackId)
                is LibraryCommand.Shuffle -> play(command.source, startShuffled = true)
                is LibraryCommand.Enqueue -> enqueue(command)
            }

        private fun play(
            source: PlaybackSource,
            startTrackId: Long? = null,
            startShuffled: Boolean = false,
        ) {
            viewModelScope.launch {
                val command = PlayerCommand.PlayContext(source, startTrackId, startShuffled)
                val event =
                    when (queueOrders.withLock { queue.playContext(command) }) {
                        is OperationResult.Success -> LibraryUiEvent.NavigateToPlayer
                        is OperationResult.Failure -> LibraryUiEvent.PlaybackUnavailable
                    }
                _events.send(event)
            }
        }

        private fun enqueue(command: LibraryCommand.Enqueue) {
            viewModelScope.launch {
                val order = PlayerCommand.Enqueue(command.trackId, command.mode)
                val event =
                    when (val result = queueOrders.withLock { queue.enqueue(order) }) {
                        is OperationResult.Success -> LibraryUiEvent.TrackEnqueued(command.mode)
                        is OperationResult.Failure ->
                            if (result.error == DomainError.NoActiveSession) {
                                LibraryUiEvent.EnqueueWithoutSession
                            } else {
                                LibraryUiEvent.TrackMissing
                            }
                    }
                _events.send(event)
            }
        }

        private fun selectDimension(command: LibraryCommand.SelectDimension) {
            backStack.value = listOf(LibraryNode.Root(command.dimension))
        }

        private fun push(node: LibraryNode) {
            backStack.update { it + node }
        }

        private fun navigateUp() {
            backStack.update { if (it.size > 1) it.dropLast(1) else it }
        }

        private fun setTextFilter(query: String) {
            searchInput.value = query
        }

        private fun contentFor(
            node: LibraryNode,
            filter: String?,
            sort: TrackSort,
        ): Flow<LibraryContent> =
            when {
                filter == null -> contentFor(node, sort)
                node is LibraryNode.PlaylistTracks -> browseCatalog.playlistContent(node, filter, sort)
                else -> browseCatalog.trackContent(node, filter, sort)
            }

        private fun contentFor(
            node: LibraryNode,
            sort: TrackSort,
        ): Flow<LibraryContent> =
            when (node) {
                is LibraryNode.Root -> rootContent(node, sort)
                is LibraryNode.GenreArtists ->
                    dimensions.listArtists(genreId = node.genreId).map { LibraryContent.Artists(it) }
                is LibraryNode.ArtistAlbums ->
                    dimensions.listAlbums(artistId = node.artistId).map { LibraryContent.Albums(it) }
                is LibraryNode.AlbumTracks ->
                    browseCatalog(BrowseQuery(albumId = node.albumId))
                        .map { LibraryContent.Tracks(it, node.playbackSource) }
                is LibraryNode.PlaylistTracks -> browseCatalog.playlistContent(node, filter = null, sort)
            }

        private fun rootContent(
            node: LibraryNode.Root,
            sort: TrackSort,
        ): Flow<LibraryContent> =
            when (node.dimension) {
                BrowseDimension.ALL,
                BrowseDimension.MUSIC,
                BrowseDimension.PODCASTS,
                BrowseDimension.UNDEFINED,
                -> browseCatalog.trackContent(node, filter = null, sort)
                BrowseDimension.GENRES -> dimensions.listGenres().map { LibraryContent.Genres(it) }
                BrowseDimension.ARTISTS -> dimensions.listArtists().map { LibraryContent.Artists(it) }
                BrowseDimension.ALBUMS -> dimensions.listAlbums().map { LibraryContent.Albums(it) }
                BrowseDimension.PLAYLISTS -> dimensions.listPlaylists().map { LibraryContent.Playlists(it) }
            }

        companion object {
            private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
            private const val SEARCH_DEBOUNCE_MS = 280L
            private const val IMMEDIATE_MS = 0L
        }
    }
