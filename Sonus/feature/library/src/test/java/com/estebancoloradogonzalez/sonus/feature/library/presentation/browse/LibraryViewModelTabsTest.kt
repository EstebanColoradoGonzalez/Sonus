package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.LibraryUpdateState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveCatalogEmptyUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveLibraryUpdateUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** What [LibraryViewModel] lists in each tab, genre and artist, and what is played from it (US-041, US-045). */
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTabsTest {
    private val browseCatalog = mockk<BrowseCatalogUseCase>()
    private val dispatcher = UnconfinedTestDispatcher()
    private val browseQueries = mutableListOf<BrowseQuery>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): LibraryViewModel {
        val dimensions =
            DimensionUseCases(
                listGenres = mockk { every { this@mockk(any()) } returns flowOf(listOf(GENRE)) },
                listArtists = mockk { every { this@mockk(any()) } returns flowOf(listOf(ARTIST)) },
                listAlbums = mockk { every { this@mockk(any()) } returns flowOf(emptyList()) },
                listPlaylists = mockk { every { this@mockk() } returns flowOf(emptyList()) },
            )
        val observeCatalogEmpty = mockk<ObserveCatalogEmptyUseCase>()
        every { browseCatalog(capture(browseQueries)) } returns flowOf(listOf(TrackViewBuilder().build()))
        every { observeCatalogEmpty() } returns flowOf(false)
        val observeLibraryUpdate = mockk<ObserveLibraryUpdateUseCase>()
        every { observeLibraryUpdate() } returns MutableStateFlow(LibraryUpdateState())
        val queue = QueueUseCases(mockk(), mockk())
        return LibraryViewModel(browseCatalog, dimensions, queue, observeCatalogEmpty, observeLibraryUpdate)
    }

    private fun TestScope.keepSubscribed(viewModel: LibraryViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `asks for the tracks of a type and plays all of them in the order chosen when its tab is selected`() =
        runTest(dispatcher) {
            // Arrange (US-041 RN-02, QA-06)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SetSort(TrackSort.ARTIST_ASC))
            val types =
                mapOf(
                    BrowseDimension.ALL to null,
                    BrowseDimension.MUSIC to ContentType.MUSIC,
                    BrowseDimension.PODCASTS to ContentType.PODCAST,
                    BrowseDimension.UNDEFINED to ContentType.UNKNOWN,
                )
            val queries = mutableListOf<BrowseQuery>()
            val sources = mutableListOf<PlaybackSource?>()

            // Act
            types.keys.forEach {
                vm.onCommand(LibraryCommand.SelectDimension(it))
                queries += browseQueries.last()
                sources += (vm.uiState.value.content as LibraryContent.Tracks).source
            }

            // Assert
            assertThat(queries)
                .containsExactlyElementsIn(
                    types.values.map { BrowseQuery(contentType = it, sort = TrackSort.ARTIST_ASC) },
                ).inOrder()
            assertThat(sources)
                .containsExactlyElementsIn(types.values.map { PlaybackSource.Library(it, TrackSort.ARTIST_ASC) })
                .inOrder()
        }

    @Test
    fun `plays the whole tab when a track found in it is tapped`() =
        runTest(dispatcher) {
            // Arrange (US-041 Scenario 7)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.UNDEFINED))

            // Act
            vm.onCommand(LibraryCommand.SetTextFilter("Queen"))
            advanceUntilIdle()

            // Assert
            assertThat(browseQueries.last())
                .isEqualTo(BrowseQuery(contentType = ContentType.UNKNOWN, textFilter = "Queen"))
            assertThat((vm.uiState.value.content as LibraryContent.Tracks).source)
                .isEqualTo(PlaybackSource.Library(ContentType.UNKNOWN, TrackSort.TITLE_ASC))
        }

    @Test
    fun `leaves out the undefined tracks when searching in genres, artists or albums, at any level`() =
        runTest(dispatcher) {
            // Arrange (US-041 QA-04)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SetTextFilter("Bruma"))
            advanceUntilIdle()
            val isDefinedOnly = mutableMapOf<LibraryNode, Boolean>()

            // Act
            BrowseDimension.entries.forEach {
                vm.onCommand(LibraryCommand.SelectDimension(it))
                isDefinedOnly[vm.uiState.value.currentNode] = browseQueries.last().isDefinedOnly
            }
            OPEN_COMMANDS.forEach {
                vm.onCommand(it)
                isDefinedOnly[vm.uiState.value.currentNode] = browseQueries.last().isDefinedOnly
            }

            // Assert
            assertThat(isDefinedOnly.filterValues { it }.keys)
                .containsExactly(
                    LibraryNode.Root(BrowseDimension.GENRES),
                    LibraryNode.Root(BrowseDimension.ARTISTS),
                    LibraryNode.Root(BrowseDimension.ALBUMS),
                    LibraryNode.GenreTracks(10, "Rock"),
                    LibraryNode.ArtistTracks(20, "Queen"),
                )
        }

    @Test
    fun `lists all the tracks of a genre or an artist and plays them in the order chosen when it is opened`() =
        runTest(dispatcher) {
            // Arrange (US-045 QA-01, QA-02, QA-08)
            val vm = viewModel()
            keepSubscribed(vm)
            val cases = TrackSort.entries.flatMap { sort -> OPEN_COMMANDS.map { it to sort } }

            // Act
            val shown =
                cases.map { (open, sort) ->
                    vm.onCommand(open)
                    vm.onCommand(LibraryCommand.SetSort(sort))
                    browseQueries.last() to (vm.uiState.value.content as LibraryContent.Tracks).source
                }

            // Assert
            val expected =
                TrackSort.entries.flatMap { sort ->
                    listOf(
                        BrowseQuery(genreId = 10, sort = sort, isDefinedOnly = true) to PlaybackSource.Genre(10, sort),
                        BrowseQuery(artistId = 20, sort = sort, isDefinedOnly = true) to
                            PlaybackSource.Artist(20, sort),
                    )
                }
            assertThat(shown).isEqualTo(expected)
        }

    @Test
    fun `plays the whole genre or artist when a track found in it is tapped`() =
        runTest(dispatcher) {
            // Arrange (US-045 QA-09)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SetTextFilter("Nadia"))
            advanceUntilIdle()

            // Act
            val shown =
                OPEN_COMMANDS.map {
                    vm.onCommand(it)
                    browseQueries.last() to (vm.uiState.value.content as LibraryContent.Tracks).source
                }

            // Assert
            assertThat(shown)
                .containsExactly(
                    BrowseQuery(genreId = 10, textFilter = "Nadia", isDefinedOnly = true) to
                        PlaybackSource.Genre(10, TrackSort.TITLE_ASC),
                    BrowseQuery(artistId = 20, textFilter = "Nadia", isDefinedOnly = true) to
                        PlaybackSource.Artist(20, TrackSort.TITLE_ASC),
                ).inOrder()
        }

    @Test
    fun `goes back to the list in one step when a row was tapped twice`() =
        runTest(dispatcher) {
            // Arrange (US-045 QA-03)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.ARTISTS))
            repeat(2) { vm.onCommand(LibraryCommand.OpenArtist(ARTIST)) }

            // Act
            vm.onCommand(LibraryCommand.NavigateUp)

            // Assert
            assertThat(vm.uiState.value.canNavigateUp).isFalse()
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Artists(listOf(ARTIST)))
        }

    @Test
    fun `keeps the search over the whole tab when leaving a genre until it is cleared`() =
        runTest(dispatcher) {
            // Arrange (US-045 QA-20)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.GENRES))
            vm.onCommand(LibraryCommand.OpenGenre(GENRE))
            vm.onCommand(LibraryCommand.SetTextFilter("Los Andes"))
            advanceUntilIdle()

            // Act
            vm.onCommand(LibraryCommand.NavigateUp)
            val left = vm.uiState.value
            vm.onCommand(LibraryCommand.ClearTextFilter)
            advanceUntilIdle()

            // Assert
            assertThat(left.textFilter).isEqualTo("Los Andes")
            assertThat((left.content as LibraryContent.Tracks).source).isNull()
            assertThat(browseQueries.last()).isEqualTo(BrowseQuery(textFilter = "Los Andes", isDefinedOnly = true))
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Genres(listOf(GENRE)))
        }

    @Test
    fun `follows the tracks of the genre when one of them leaves it`() =
        runTest(dispatcher) {
            // Arrange (US-045 QA-11)
            val vm = viewModel()
            val tracks = MutableStateFlow(listOf(TrackViewBuilder().build()))
            every { browseCatalog(BrowseQuery(genreId = 10, isDefinedOnly = true)) } returns tracks
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.OpenGenre(GENRE))

            // Act
            tracks.value = emptyList()

            // Assert
            assertThat(vm.uiState.value.currentNode).isEqualTo(LibraryNode.GenreTracks(10, "Rock"))
            assertThat(vm.uiState.value.content.isEmpty).isTrue()
        }

    @Test
    fun `keeps what the shown list plays when the one of another tab is still loading`() =
        runTest(dispatcher) {
            // Arrange (US-041): the podcasts never arrive
            val vm = viewModel()
            every { browseCatalog(BrowseQuery(contentType = ContentType.PODCAST)) } returns emptyFlow()
            keepSubscribed(vm)

            // Act
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PODCASTS))
            val state = vm.uiState.value

            // Assert
            assertThat(state.currentNode).isEqualTo(LibraryNode.Root(BrowseDimension.PODCASTS))
            assertThat(state.contentNode).isEqualTo(LibraryNode.Root(BrowseDimension.ALL))
            assertThat((state.content as LibraryContent.Tracks).source).isEqualTo(ALL_TRACKS)
        }

    private companion object {
        val GENRE = GenreView(id = 10, name = "Rock", trackCount = 3)
        val ARTIST = ArtistView(id = 20, name = "Queen", trackCount = 12)
        val OPEN_COMMANDS = listOf(LibraryCommand.OpenGenre(GENRE), LibraryCommand.OpenArtist(ARTIST))
        val ALL_TRACKS = PlaybackSource.Library(contentType = null, TrackSort.TITLE_ASC)
    }
}
