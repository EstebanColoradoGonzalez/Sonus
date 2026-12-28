package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkReport
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedReason
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedTrack
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Changes the artwork of an album file by file (US-043 RN-09), one album at a time. It belongs to no screen, so it goes
 * on without them and its end is still there when the Listener comes back (RN-16). If the system closes the app, what
 * was left is not taken up again (Scenario 11).
 */
@Singleton
class AlbumArtworkCoordinator
    @Inject
    constructor(
        private val metadataEditor: MetadataEditor,
        private val libraryWriteLock: LibraryWriteLock,
        dispatcherProvider: DispatcherProvider,
    ) {
        private val _state = MutableStateFlow<AlbumArtworkState>(AlbumArtworkState.Idle)
        val state: StateFlow<AlbumArtworkState> = _state.asStateFlow()

        private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.default)

        /**
         * Applies [change] to the targets of [plan] and returns as soon as it starts. Fails with `ScanInProgress`,
         * changing nothing, when something else is working on the files (RN-13).
         */
        suspend fun start(
            plan: AlbumArtworkPlan,
            change: ArtworkChange,
        ): OperationResult<Unit> {
            val hasStarted = CompletableDeferred<Boolean>()
            scope.launch {
                val report =
                    libraryWriteLock.ifFree {
                        _state.value = AlbumArtworkState.Saving(current = 1, total = plan.targets.size)
                        hasStarted.complete(true)
                        metadataEditor.recoverInterrupted()
                        plan.reportOf(change, saveEach(plan, change))
                    }
                if (report == null) {
                    hasStarted.complete(false)
                } else {
                    _state.value = AlbumArtworkState.Finished(report)
                }
            }
            return if (hasStarted.await()) {
                OperationResult.Success(Unit)
            } else {
                OperationResult.Failure(DomainError.ScanInProgress)
            }
        }

        /** Ends once the file in progress is saved (Scenario 7). */
        fun stop() = _state.update { if (it is AlbumArtworkState.Saving) it.copy(isStopping = true) else it }

        /** The Listener has seen how it ended. */
        fun dismiss() = _state.update { if (it is AlbumArtworkState.Finished) AlbumArtworkState.Idle else it }

        /** How each target that was reached ended. */
        private suspend fun saveEach(
            plan: AlbumArtworkPlan,
            change: ArtworkChange,
        ): Map<TrackId, OperationResult<Unit>> {
            val results = mutableMapOf<TrackId, OperationResult<Unit>>()
            for ((index, target) in plan.targets.withIndex()) {
                if (!advanceTo(index + 1)) {
                    break
                }
                val edit = MetadataCommand.EditTags(target.trackId, emptyMap(), contentType = null, change)
                results[target.trackId] = metadataEditor.editWithinTurn(edit)
            }
            return results
        }

        /** Tells that the track in the place [current] is next, unless the Listener stopped before. */
        private fun advanceTo(current: Int): Boolean {
            val state =
                _state.updateAndGet {
                    if (it is AlbumArtworkState.Saving && !it.isStopping) it.copy(current = current) else it
                }
            return state is AlbumArtworkState.Saving && !state.isStopping
        }

        private fun AlbumArtworkPlan.reportOf(
            change: ArtworkChange,
            results: Map<TrackId, OperationResult<Unit>>,
        ) = AlbumArtworkReport(
            isRemoval = change == ArtworkChange.Remove,
            changed = results.values.count { it is OperationResult.Success },
            total = targets.size,
            unchanged =
                entries.mapNotNull { entry ->
                    val reason = entry.exclusion ?: results[entry.trackId].toUnchangedReason()
                    reason?.let { UnchangedTrack(entry.trackId, entry.title, it) }
                },
        )

        /** `null` when it was changed. */
        private fun OperationResult<Unit>?.toUnchangedReason(): UnchangedReason? =
            when (this) {
                null -> UnchangedReason.NOT_REACHED
                is OperationResult.Success -> null
                is OperationResult.Failure -> error.toUnchangedReason()
            }

        private fun DomainError.toUnchangedReason(): UnchangedReason =
            when (this) {
                DomainError.TrackInUse -> UnchangedReason.IN_PLAYER
                DomainError.PermissionRevoked -> UnchangedReason.NO_PERMISSION
                DomainError.StorageFull -> UnchangedReason.STORAGE_FULL
                DomainError.FileUnavailable,
                is DomainError.EntityNotFound,
                -> UnchangedReason.GONE
                DomainError.TagWriteFailed,
                DomainError.ScanInProgress,
                DomainError.ImageUnreadable,
                DomainError.StorageIo,
                DomainError.ConfirmationRequired,
                DomainError.CatalogNotUpdated,
                DomainError.PermissionDenied,
                DomainError.DuplicateSourceFolder,
                is DomainError.ScanAborted,
                DomainError.SettingsPersistenceFailed,
                DomainError.EmptyPlayableQueue,
                DomainError.ReorderMismatch,
                DomainError.NoActiveSession,
                DomainError.ValidationBlankName,
                -> UnchangedReason.NOT_SAVED
            }
    }
