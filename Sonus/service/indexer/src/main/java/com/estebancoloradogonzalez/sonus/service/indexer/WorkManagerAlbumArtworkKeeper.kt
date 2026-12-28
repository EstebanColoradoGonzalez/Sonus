package com.estebancoloradogonzalez.sonus.service.indexer

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.estebancoloradogonzalez.sonus.core.domain.port.AlbumArtworkKeeper
import javax.inject.Inject

/**
 * WorkManager-backed [AlbumArtworkKeeper]. Only one album is changed at a time, so the last request is the good one.
 */
class WorkManagerAlbumArtworkKeeper
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : AlbumArtworkKeeper {
        override fun keepWorking() {
            workManager.enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<AlbumArtworkWorker>().build(),
            )
        }

        private companion object {
            const val UNIQUE_WORK_NAME = "album_artwork"
        }
    }
