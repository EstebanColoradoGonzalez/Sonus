package com.estebancoloradogonzalez.sonus.service.indexer

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumArtworkStateUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Goes along with the change of the artwork of an album without doing it: while it waits, the system neither freezes
 * the app nor lets the processor sleep (US-043 RN-16). If the app was closed and this is launched again, there is
 * nothing in progress and it ends, so the rest of the album is not changed by itself (Scenario 11).
 */
@HiltWorker
class AlbumArtworkWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val observeAlbumArtworkState: ObserveAlbumArtworkStateUseCase,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            observeAlbumArtworkState().first { it !is AlbumArtworkState.Saving }
            return Result.success()
        }
    }
