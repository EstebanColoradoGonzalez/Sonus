package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives changing the artwork of the album on screen (US-043, `TRG-META-02`): asks what to confirm and shows how it
 * goes. The change does not belong to it, so it goes on without this screen (RN-16). Its notices are ones of the
 * library.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AlbumArtworkViewModel
    @Inject
    constructor(
        browseCatalog: BrowseCatalogUseCase,
        private val artwork: AlbumArtworkUseCases,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AlbumArtworkUiState())
        val uiState: StateFlow<AlbumArtworkUiState> = _uiState.asStateFlow()

        private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)
        val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

        private val _imageRequests = Channel<Unit>(Channel.CONFLATED)

        /** Each time that the Listener has to choose an image. */
        val imageRequests: Flow<Unit> = _imageRequests.receiveAsFlow()

        private val albumId = MutableStateFlow<Long?>(null)

        /** What leads to the confirmation, and keeps it up to date. */
        private var asking: Job? = null

        init {
            viewModelScope.launch {
                albumId
                    .flatMapLatest { id -> id?.let { browseCatalog(BrowseQuery(albumId = it)) } ?: flowOf(emptyList()) }
                    .collect { tracks ->
                        _uiState.update { it.copy(hasArtwork = tracks.any { track -> track.hasEmbeddedArtwork }) }
                    }
            }
            viewModelScope.launch { artwork.observeState().collect(::showProgress) }
        }

        fun onCommand(command: AlbumArtworkCommand) {
            when (command) {
                is AlbumArtworkCommand.ShowAlbum -> albumId.value = command.albumId
                AlbumArtworkCommand.ChooseImage -> ask(::requestImage)
                is AlbumArtworkCommand.UseImage -> ask { id -> useImage(id, command.uri) }
                AlbumArtworkCommand.Remove -> ask { id -> askToConfirm(id, ArtworkChange.Remove) }
                AlbumArtworkCommand.Confirm -> confirm()
                AlbumArtworkCommand.Cancel -> closeConfirmation()
                AlbumArtworkCommand.Stop -> artwork.stop()
                AlbumArtworkCommand.DismissResult -> artwork.dismissResult()
            }
        }

        /** Nothing is asked outside an album, as when the system closed the app while the image was being chosen. */
        private fun ask(question: suspend (Long) -> Unit) {
            val id = albumId.value ?: return
            asking?.cancel()
            asking = viewModelScope.launch { question(id) }
        }

        private suspend fun requestImage(id: Long) {
            if (artwork.observePlan(id, false).first().targets.isEmpty()) {
                _events.send(LibraryUiEvent.AlbumArtworkUnchangeable)
            } else {
                _imageRequests.send(Unit)
            }
        }

        private suspend fun useImage(
            id: Long,
            uri: String,
        ) {
            when (val image = artwork.prepare(uri)) {
                is OperationResult.Success -> askToConfirm(id, ArtworkChange.Replace(image.data))
                is OperationResult.Failure -> _events.send(LibraryUiEvent.ImageUnreadable)
            }
        }

        /** The question follows the library and the player, until there is nothing left to change. */
        private suspend fun askToConfirm(
            id: Long,
            change: ArtworkChange,
        ) {
            artwork.observePlan(id, change == ArtworkChange.Remove)
                .onEach { plan ->
                    val confirmation = AlbumArtworkConfirmation(change, plan).takeIf { plan.targets.isNotEmpty() }
                    _uiState.update { it.copy(confirmation = confirmation) }
                }.first { it.targets.isEmpty() }
            _events.send(LibraryUiEvent.AlbumArtworkUnchangeable)
        }

        private fun closeConfirmation() {
            asking?.cancel()
            _uiState.update { it.copy(confirmation = null) }
        }

        /** Only what the Listener saw is changed (RN-11). */
        private fun confirm() {
            val confirmed = _uiState.value.confirmation ?: return
            closeConfirmation()
            viewModelScope.launch {
                when (artwork.change(confirmed.plan, confirmed.change)) {
                    is OperationResult.Success -> Unit
                    is OperationResult.Failure -> _events.send(LibraryUiEvent.AlbumArtworkBusy)
                }
            }
        }

        /** When every track was changed there is nothing to explain, so a notice is enough. */
        private suspend fun showProgress(progress: AlbumArtworkState) {
            if (progress is AlbumArtworkState.Finished && progress.report.isComplete) {
                artwork.dismissResult()
                val isRemoval = progress.report.isRemoval
                _events.send(if (isRemoval) LibraryUiEvent.AlbumArtworkRemoved else LibraryUiEvent.AlbumArtworkChanged)
            } else {
                _uiState.update { it.copy(progress = progress) }
            }
        }
    }
