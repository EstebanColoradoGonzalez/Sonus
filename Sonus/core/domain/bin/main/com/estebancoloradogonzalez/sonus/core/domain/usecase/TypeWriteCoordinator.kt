package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackTypeRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TypeWriteKeeper
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Changes the type of a track right away and writes it in its file afterwards, one file at a time and without anybody
 * waiting for it (US-046 RN-08). The one of the current track waits until it no longer is. What fails is tried again
 * only when the app is opened, or when the Listener changes it again (RN-05).
 *
 * It belongs to no screen, so it goes on without them.
 */
@Singleton
class TypeWriteCoordinator
    @Inject
    constructor(
        private val trackTypes: TrackTypeRepository,
        private val metadataEditor: MetadataEditor,
        private val libraryWriteLock: LibraryWriteLock,
        private val typeWriteKeeper: TypeWriteKeeper,
        playbackController: PlaybackController,
        dispatcherProvider: DispatcherProvider,
    ) {
        private val _isWriting = MutableStateFlow(false)
        val isWriting: StateFlow<Boolean> = _isWriting.asStateFlow()

        private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.default)
        private val isVisible = MutableStateFlow(false)

        /** The tracks to write, in order. The ones that failed are not here. */
        private val waiting = MutableStateFlow<Set<TrackId>>(emptySet())
        private val requests = Channel<Unit>(Channel.CONFLATED)

        init {
            scope.launch {
                playbackController.observeNowPlaying()
                    .map { it.trackInPlayerId }
                    .distinctUntilChanged()
                    .collect { requests.trySend(Unit) }
            }
            scope.launch { requests.receiveAsFlow().collect { writeWaiting() } }
        }

        /** The app is shown or hidden. Showing it is opening it, so whatever is pending is tried once. */
        fun onVisibilityChanged(isVisible: Boolean) {
            val wasVisible = this.isVisible.getAndUpdate { isVisible }
            when {
                isVisible && !wasVisible -> scope.launch { write(trackTypes.pendingTrackIds()) }
                !isVisible && wasVisible && isWriting.value -> typeWriteKeeper.keepWorking()
            }
        }

        /**
         * Changes the type of [trackId], even if whoever asked for it is gone. Fails with `ScanInProgress`, changing
         * nothing, when something else that the Listener asked for is working (RN-08).
         */
        suspend fun change(
            trackId: TrackId,
            contentType: ContentType,
        ): OperationResult<Unit> =
            scope.async {
                val result =
                    libraryWriteLock.ifNoOrder { trackTypes.change(trackId, contentType) }
                        ?: OperationResult.Failure(DomainError.ScanInProgress)
                when (result) {
                    is OperationResult.Success -> write(setOf(trackId))
                    is OperationResult.Failure -> Unit
                }
                result
            }.await()

        private fun write(trackIds: Set<TrackId>) {
            waiting.update { it + trackIds }
            requests.trySend(Unit)
        }

        /** Each track is taken out before writing it, so that one that changes again meanwhile is written again. */
        private suspend fun writeWaiting() {
            var inPlayer = emptySet<TrackId>()
            while (true) {
                val trackId = waiting.value.firstOrNull { it !in inPlayer } ?: break
                startWriting()
                val result =
                    libraryWriteLock.afterOrders {
                        waiting.update { it - trackId }
                        metadataEditor.writePendingType(trackId)
                    }
                if (result == OperationResult.Failure(DomainError.TrackInUse)) {
                    inPlayer = inPlayer + trackId
                    waiting.update { it + trackId }
                }
            }
            _isWriting.value = false
        }

        /** With the app hidden the system could freeze it with a file halfway. */
        private fun startWriting() {
            val wasWriting = _isWriting.getAndUpdate { true }
            if (!wasWriting && !isVisible.value) {
                typeWriteKeeper.keepWorking()
            }
        }
    }
