package com.estebancoloradogonzalez.sonus.service.indexer

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryUpdateKeeper
import javax.inject.Inject

/** WorkManager-backed [LibraryUpdateKeeper]. There is one update at a time, so the last request is the good one. */
class WorkManagerLibraryUpdateKeeper
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : LibraryUpdateKeeper {
        override fun keepWorking() {
            workManager.enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<LibraryUpdateWorker>().build(),
            )
        }

        private companion object {
            const val UNIQUE_WORK_NAME = "library_update"
        }
    }
