package com.estebancoloradogonzalez.sonus.service.indexer

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.estebancoloradogonzalez.sonus.core.domain.port.TypeWriteKeeper
import javax.inject.Inject

/** WorkManager-backed [TypeWriteKeeper]. One is enough for all the files, so the last request is the good one. */
class WorkManagerTypeWriteKeeper
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : TypeWriteKeeper {
        override fun keepWorking() {
            workManager.enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<TypeWriteWorker>().build(),
            )
        }

        private companion object {
            const val UNIQUE_WORK_NAME = "type_write"
        }
    }
