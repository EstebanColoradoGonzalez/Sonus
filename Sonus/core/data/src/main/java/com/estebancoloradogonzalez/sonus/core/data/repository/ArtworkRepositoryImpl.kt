package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * Reads the embedded artwork with the platform [MediaMetadataRetriever], as the scan does to know that it is there.
 * When the file carries several, the platform chooses (US-040 RN-04).
 */
class ArtworkRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val dispatcherProvider: DispatcherProvider,
    ) : ArtworkRepository {
        // The platform throws RuntimeException for a damaged or absent file and for a revoked permission. All of them,
        // and an image that does not fit in memory, mean the same here: there is nothing to show (US-040 Scenario 7).
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        override suspend fun read(uri: String): ByteArray? =
            withContext(dispatcherProvider.io) {
                try {
                    embeddedPictureOf(uri)
                } catch (error: RuntimeException) {
                    null
                } catch (error: IOException) {
                    null
                } catch (error: OutOfMemoryError) {
                    null
                }
            }

        private fun embeddedPictureOf(uri: String): ByteArray? {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(context, Uri.parse(uri))
                retriever.embeddedPicture
            } finally {
                retriever.release()
            }
        }
    }
