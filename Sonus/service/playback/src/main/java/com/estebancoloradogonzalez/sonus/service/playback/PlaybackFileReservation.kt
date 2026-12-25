package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackFileReservation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.InterruptedIOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Makes the engine wait for the files that are being written (US-031 RN-09) or deleted (US-038). It outlives
 * the [PlaybackService], which takes part in it only while it runs. The current track is told on the thread of the
 * engine, so it cannot change between asking and reserving.
 */
@Singleton
class PlaybackFileReservation
    @Inject
    constructor(
        private val dispatcherProvider: DispatcherProvider,
    ) : TrackFileReservation {
        /** `null` until it is known which files were left halfway. */
        private val reservedUris = MutableStateFlow<Set<String>?>(null)
        private var files: QueueFileCoordinator? = null
        private var onReleased: () -> Unit = {}

        /** The engine starts to use [files]; [onReleased] is called when one of them can be read again. */
        fun attach(
            files: QueueFileCoordinator,
            onReleased: () -> Unit,
        ) {
            this.files = files
            this.onReleased = onReleased
        }

        /** The engine is gone. */
        fun detach() {
            files = null
            onReleased = {}
        }

        override suspend fun reserveInterrupted(uris: Set<String>) = reservedUris.update { it.orEmpty() + uris }

        override suspend fun reserve(
            trackId: TrackId,
            uri: String,
        ): Boolean =
            withContext(dispatcherProvider.main) {
                val isFree = files?.isInUse(trackId) != true
                if (isFree) {
                    // Closed first: what is dropped is opened again right away.
                    reservedUris.update { it.orEmpty() + uri }
                    files?.dropReadAhead(trackId, uri)
                }
                isFree
            }

        override suspend fun reserveForDeletion(uri: String) =
            withContext(dispatcherProvider.main) { reservedUris.update { it.orEmpty() + uri } }

        override suspend fun release(uri: String) =
            withContext(dispatcherProvider.main) {
                reservedUris.update { it.orEmpty() - uri }
                onReleased()
            }

        /** Blocks the thread that loads the files until the one at [uri] can be opened. */
        fun awaitOpenable(uri: String) {
            if (isOpenable(uri, reservedUris.value)) {
                return
            }
            try {
                runBlocking { reservedUris.first { isOpenable(uri, it) } }
            } catch (error: InterruptedException) {
                // The engine no longer wants the file.
                throw InterruptedIOException("The file is no longer needed").apply { initCause(error) }
            }
        }

        private fun isOpenable(
            uri: String,
            reserved: Set<String>?,
        ): Boolean = reserved != null && uri !in reserved
    }
