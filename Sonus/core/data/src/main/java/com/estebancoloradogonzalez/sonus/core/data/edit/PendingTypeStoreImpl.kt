package com.estebancoloradogonzalez.sonus.core.data.edit

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** [PendingTypeStore] with an empty private file per track, out of the backups of the system (US-046 RN-07). */
@Singleton
class PendingTypeStoreImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : PendingTypeStore {
        private val root: File
            get() = File(context.noBackupFilesDir, ROOT)

        private val ids by lazy { MutableStateFlow(root.list().orEmpty().mapNotNull(String::toLongOrNull).toSet()) }

        override fun trackIds(): Set<Long> = ids.value

        override fun observe(): Flow<Set<Long>> = ids.asStateFlow()

        override fun add(trackId: Long) {
            root.mkdirs()
            val file = fileOf(trackId)
            if (!file.createNewFile() && !file.exists()) {
                throw IOException("The pending type cannot be registered")
            }
            ids.update { it + trackId }
        }

        override fun remove(trackId: Long) {
            // If it stays, comparing it with the file the next time is enough to forget it.
            fileOf(trackId).delete()
            ids.update { it - trackId }
        }

        private fun fileOf(trackId: Long) = File(root, trackId.toString())

        private companion object {
            const val ROOT = "pending_types"
        }
    }
