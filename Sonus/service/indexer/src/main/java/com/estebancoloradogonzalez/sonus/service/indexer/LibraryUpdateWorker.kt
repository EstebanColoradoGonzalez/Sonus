package com.estebancoloradogonzalez.sonus.service.indexer

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveLibraryUpdateUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Goes along with the automatic update of the library without doing it: while it waits, the system does not freeze the
 * app, so an update that had started when the app was hidden ends (US-044 RN-01). If the app was closed and this is
 * launched again, there is nothing in progress and it ends.
 */
@HiltWorker
class LibraryUpdateWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val observeLibraryUpdate: ObserveLibraryUpdateUseCase,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            observeLibraryUpdate().first { !it.isUpdating }
            return Result.success()
        }
    }
