package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkDraftRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/** [ArtworkDraftRepository] with a private file, out of the backups of the system. */
class ArtworkDraftRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val dispatcherProvider: DispatcherProvider,
    ) : ArtworkDraftRepository {
        private val draft: File
            get() = File(context.noBackupFilesDir, NAME)

        @Suppress("SwallowedException") // The image is still in the form: only a copy of it is missing.
        override suspend fun save(image: PreparedArtwork) =
            withContext(dispatcherProvider.io) {
                try {
                    draft.writeBytes(image.bytes)
                } catch (error: IOException) {
                    draft.delete()
                    Unit
                }
            }

        @Suppress("SwallowedException") // Without a copy there is nothing to recover.
        override suspend fun load(): PreparedArtwork? =
            withContext(dispatcherProvider.io) {
                try {
                    val bytes = draft.readBytes()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    PreparedArtwork(bytes, bounds.outWidth, bounds.outHeight).takeIf { it.width > 0 && it.height > 0 }
                } catch (error: IOException) {
                    null
                }
            }

        /** Also when whoever asked for it is gone: no copy may be left (US-043 RN-14). */
        override suspend fun clear() =
            withContext(NonCancellable + dispatcherProvider.io) {
                draft.delete()
                Unit
            }

        private companion object {
            const val NAME = "artwork_draft.jpg"
        }
    }
