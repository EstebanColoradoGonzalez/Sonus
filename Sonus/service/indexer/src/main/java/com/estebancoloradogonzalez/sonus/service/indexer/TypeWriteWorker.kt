package com.estebancoloradogonzalez.sonus.service.indexer

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveTypeWritingUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Goes along with the types that are being written in their files without writing them: while it waits, the system does
 * not freeze the app with a file halfway (US-046 RN-09). If the app was closed and this is launched again, there is
 * nothing in progress and it ends.
 */
@HiltWorker
class TypeWriteWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val observeTypeWriting: ObserveTypeWritingUseCase,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            observeTypeWriting().first { isWriting -> !isWriting }
            return Result.success()
        }
    }
