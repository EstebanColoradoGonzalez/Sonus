package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.LibraryUpdateState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.WaitingFiles
import com.estebancoloradogonzalez.sonus.core.domain.port.CatalogRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryChangeSource
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryUpdateKeeper
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.port.SettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.SourceFolderRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the library up to date by itself (US-044), one update at a time and only when something asks for it: the app is
 * shown, a folder is added, or the device tells that something changed while the app is on screen or sounding (RN-01,
 * RN-14). Whatever is asked for during an update is attended by another one, so nothing is lost (RN-04). A failure is
 * not told: the next request tries again (Scenario 11).
 *
 * It belongs to no screen, and does nothing until the first run is over, which has its own scan (US-003).
 */
@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // What it updates, what asks for it and what it must respect.
class LibraryUpdateCoordinator
    @Inject
    constructor(
        private val sourceFolderRepository: SourceFolderRepository,
        private val catalogRepository: CatalogRepository,
        private val metadataEditor: MetadataEditor,
        private val libraryWriteLock: LibraryWriteLock,
        private val settingsRepository: SettingsRepository,
        private val changeSource: LibraryChangeSource,
        private val updateKeeper: LibraryUpdateKeeper,
        playbackController: PlaybackController,
        dispatcherProvider: DispatcherProvider,
    ) {
        private val _state = MutableStateFlow(LibraryUpdateState())
        val state: StateFlow<LibraryUpdateState> = _state.asStateFlow()

        private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.default)
        private val isVisible = MutableStateFlow(false)
        private val requests = Channel<Unit>(Channel.CONFLATED)
        private val waitingChecks = Channel<Unit>(Channel.CONFLATED)

        /** Something changed and no update has read the folders since. */
        private val isNoticePending = MutableStateFlow(false)

        private val isInUse: StateFlow<Boolean> =
            combine(isVisible, playbackController.observeNowPlaying()) { isVisible, nowPlaying ->
                isVisible || nowPlaying.status in SOUNDING
            }.stateIn(scope, SharingStarted.Eagerly, initialValue = false)

        init {
            scope.launch { followNotices() }
            scope.launch { waitingChecks.receiveAsFlow().collectLatest { followWaitingFiles() } }
            scope.launch {
                requests.receiveAsFlow().collect { attend() }
            }
        }

        /** The app is shown or hidden. An update that is in progress when hidden goes on until it ends (RN-01). */
        fun onVisibilityChanged(isVisible: Boolean) {
            val wasVisible = this.isVisible.getAndUpdate { isVisible }
            when {
                isVisible && !wasVisible -> requests.trySend(Unit)
                !isVisible && wasVisible && state.value.isUpdating -> updateKeeper.keepWorking()
            }
        }

        /** The tracks of the folder [id] are brought in without asking for a scan (Scenario 5). */
        fun onFolderAdded(id: FolderId) {
            _state.update { it.copy(addedFolderIds = it.addedFolderIds + id) }
            requests.trySend(Unit)
        }

        /** The Listener asked for a scan, which may have left out files that were being copied. */
        fun onScanEnded() {
            requests.trySend(Unit)
        }

        /** The first run is over: its scan has read everything, except for what came afterwards or was being copied. */
        fun onOnboardingCompleted() {
            if (isNoticePending.value) {
                requests.trySend(Unit)
            } else {
                waitingChecks.trySend(Unit)
            }
        }

        /** Several changes together ask for a single update, that does not wait for them to end (Scenario 6). */
        private suspend fun followNotices() =
            isInUse.flatMapLatest { if (it) changeSource.changes else emptyFlow() }
                .conflate()
                .collect {
                    isNoticePending.value = true
                    delay(GATHERING_MS)
                    requests.trySend(Unit)
                }

        private suspend fun attend() {
            if (!settingsRepository.isOnboardingCompleted()) {
                return
            }
            _state.update { it.copy(isWorking = true) }
            do {
                val isDone = libraryWriteLock.yielding { updateInTurn() }
            } while (isDone == null)
            _state.update { it.copy(isWorking = false) }
            waitingChecks.trySend(Unit)
            delay(SPACING_MS)
        }

        private suspend fun updateInTurn() {
            metadataEditor.recoverInterrupted()
            isNoticePending.value = false
            val added = state.value.addedFolderIds
            val result = catalogRepository.update(sourceFolderRepository.observeAll().first())
            _state.update {
                val unread =
                    when (result) {
                        is OperationResult.Success -> (it.unreadFolderIds + added) intersect result.data
                        is OperationResult.Failure -> it.unreadFolderIds
                    }
                it.copy(addedFolderIds = it.addedFolderIds - added, unreadFolderIds = unread)
            }
        }

        /**
         * Asks for an update once a file that was being copied is complete, which the device may not tell. With the app
         * out of use, one that never ends is left for the next time.
         */
        private suspend fun followWaitingFiles() {
            var checksOutOfUse = 0
            while (checksOutOfUse < MAX_CHECKS_OUT_OF_USE) {
                delay(WAITING_CHECK_MS)
                when (catalogRepository.waitingFiles()) {
                    WaitingFiles.NONE -> return
                    WaitingFiles.WAITING -> checksOutOfUse = if (isInUse.value) 0 else checksOutOfUse + 1
                    WaitingFiles.READY -> {
                        requests.trySend(Unit)
                        return
                    }
                }
            }
        }

        private companion object {
            val SOUNDING = setOf(PlaybackStatus.PREPARING, PlaybackStatus.PLAYING)
            const val GATHERING_MS = 1_000L
            const val SPACING_MS = 2_000L
            const val WAITING_CHECK_MS = 1_000L
            const val MAX_CHECKS_OUT_OF_USE = 60
        }
    }
